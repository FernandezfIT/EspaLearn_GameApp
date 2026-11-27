"""Acceso temporal de demo: PC-IP:8081 -> backend INALTERADO 127.0.0.1:8080.

Sólo PC y teléfono indicados; sin credenciales ni MySQL expuesto. No es un proxy
público ni una solución de autenticación/HTTPS de producción. No crea recorridos.
El firewall se configura por separado y nunca se desactiva.
"""
import argparse
from collections import defaultdict, deque
import http.client
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import ipaddress
import json
import re
import threading
import time
from urllib.parse import parse_qs, urlsplit

PRIVADAS = tuple(ipaddress.ip_network(n) for n in ('10.0.0.0/8', '172.16.0.0/12', '192.168.0.0/16'))
UUID = r'[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'
RAIZ = r'/api/v1/aprendices/' + UUID
RID = RAIZ + r'/recorridos/' + UUID
ETAPA = RID + r'/etapas/(descubrir|con_apoyo|menos_apoyo)'
RUTAS = {
    'GET': [r'/salud-demo', r'/api/v1/catalogo', RAIZ + r'/(mapa|progreso)', RAIZ + r'/recorridos/activo',
            RID, RAIZ + r'/recorridos/solicitudes-inicio/' + UUID, ETAPA, ETAPA + r'/feedback'],
    'POST': [RAIZ + r'/recorridos', ETAPA + r'/feedback'],
    'PUT': [ETAPA],
    'DELETE': [RID],
}
HOP = {'connection', 'keep-alive', 'proxy-authenticate', 'proxy-authorization', 'te', 'trailer',
       'transfer-encoding', 'upgrade', 'content-length', 'server', 'date', 'access-control-allow-origin'}


def privada(texto):
    ip = ipaddress.ip_address(texto)
    if ip.version != 4 or not any(ip in n for n in PRIVADAS):
        raise ValueError('Sólo IPv4 RFC1918 literal, nunca 0.0.0.0 ni dirección pública')
    return str(ip)


def ruta_permitida(metodo, destino):
    u = urlsplit(destino)
    if u.scheme or u.netloc or u.fragment or not any(re.fullmatch(p, u.path) for p in RUTAS.get(metodo, [])):
        return False
    if u.query:
        q = parse_qs(u.query, keep_blank_values=True)
        if set(q) != {'version'} or len(q['version']) != 1 or not re.fullmatch(r'[A-Za-z0-9_.-]{1,80}', q['version'][0]):
            return False
        if not (u.path == '/api/v1/catalogo' or u.path.endswith(('/mapa', '/progreso'))):
            return False
    return True


class Servidor(ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = True
    request_queue_size = 8

    def __init__(self, pc, telefono, *, puerto=8081, backend=8080):
        # Lista explícita de clientes; no se confunde teléfono con gateway/router.
        clientes = [telefono] if isinstance(telefono, str) else telefono
        self.permitidas = {pc, *clientes}
        self.pc = pc
        self.backend = backend
        self.limite = threading.BoundedSemaphore(8)
        self.lock = threading.Lock()
        self.recientes = defaultdict(deque)
        super().__init__((pc, puerto), Peticion)


class Peticion(BaseHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'

    def setup(self):
        super().setup()
        self.connection.settimeout(25)

    def log_message(self, formato, *args):
        pass  # No escribir UUID, cuerpos, credenciales ni datos del jugador en logs.

    def handle_expect_100(self):
        self.enviar(417, b'{"codigo":"EXPECT_NO_ADMITIDO"}')
        return False

    def enviar(self, estado, cuerpo, cabeceras=None):
        self.close_connection = True
        self.send_response(estado)
        if not cabeceras:
            self.send_header('Content-Type', 'application/json; charset=utf-8')
        for nombre, valor in cabeceras or []:
            if nombre.lower() not in HOP:
                self.send_header(nombre, valor)
        self.send_header('Content-Length', str(len(cuerpo)))
        self.send_header('Connection', 'close')
        self.send_header('Cache-Control', 'no-store')
        self.end_headers()
        try:
            self.wfile.write(cuerpo)
        except (BrokenPipeError, ConnectionResetError):
            pass

    def procesar(self):
        if self.client_address[0] not in self.server.permitidas:
            self.enviar(403, b'{"codigo":"SOLO_TELEFONO_AUTORIZADO"}')
            return
        if self.headers.get('Origin') or self.headers.get('Transfer-Encoding'):
            self.enviar(403, b'{"codigo":"NAVEGACION_CRUZADA_NO_ADMITIDA"}')
            return
        puerto = self.server.server_port
        if self.headers.get('Host') not in {f'{self.server.pc}:{puerto}', f'espalearn.test:{puerto}'}:
            self.enviar(400, b'{"codigo":"HOST_NO_PERMITIDO"}')
            return
        if not ruta_permitida(self.command, self.path):
            self.enviar(404, b'{"codigo":"RUTA_NO_PERMITIDA"}')
            return
        with self.server.lock:
            q = self.server.recientes[self.client_address[0]]
            ahora = time.monotonic()
            while q and q[0] < ahora - 1:
                q.popleft()
            if len(q) >= 25:
                self.enviar(429, b'{"codigo":"LIMITE_DEMO_LOCAL"}')
                return
            q.append(ahora)
        try:
            tamanos = self.headers.get_all('Content-Length') or ['0']
            if len(tamanos) != 1 or not tamanos[0].isdigit():
                raise ValueError()
            tamano = int(tamanos[0])
            if tamano > 65536:
                raise ValueError()
        except ValueError:
            self.enviar(413, b'{"codigo":"CUERPO_NO_ADMITIDO"}')
            return
        if tamano and not self.headers.get('Content-Type', '').lower().startswith('application/json'):
            self.enviar(415, b'{"codigo":"SOLO_JSON"}')
            return
        if not self.server.limite.acquire(blocking=False):
            self.enviar(503, b'{"codigo":"DEMO_OCUPADA"}')
            return
        conexion = None
        try:
            cuerpo = self.rfile.read(tamano) if tamano else None
            if cuerpo is not None and len(cuerpo) != tamano:
                raise ValueError('Cuerpo incompleto')
            conexion = http.client.HTTPConnection('127.0.0.1', self.server.backend, timeout=20)
            salud = self.path == '/salud-demo'
            destino = '/api/v1/catalogo?version=catalogo-150-v1' if salud else self.path
            conexion.request('GET' if salud else self.command, destino, body=cuerpo,
                             headers={'Content-Type': 'application/json', 'Accept': 'application/json', 'Accept-Encoding': 'identity'})
            r = conexion.getresponse()
            datos = r.read(2 * 1024 * 1024 + 1)
            if len(datos) > 2 * 1024 * 1024:
                raise ValueError('Respuesta demasiado grande')
            if salud:
                documento = json.loads(datos)
                if r.status != 200 or documento.get('versionCatalogo') != 'catalogo-150-v1' or len(documento.get('palabras', [])) != 150:
                    raise ValueError('Catálogo no disponible')
                self.enviar(200, b'{"estado":"LISTO","catalogo":150,"nube":false}')
            else:
                self.enviar(r.status, datos, r.getheaders())
        except (OSError, ValueError, http.client.HTTPException):
            self.enviar(502, b'{"codigo":"SERVIDOR_LOCAL_NO_DISPONIBLE"}')
        finally:
            if conexion:
                conexion.close()
            self.server.limite.release()

    do_GET = do_POST = do_PUT = do_DELETE = procesar


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--pc-ip', required=True)
    p.add_argument('--telefono-ip', action='append', required=True, help='Repetir para autorizar varios teléfonos')
    p.add_argument('--backend-puerto', type=int, default=8080)
    p.add_argument('--puerto', type=int, default=8081, help='8081 para la APK; otros sólo para comprobación aislada')
    args = p.parse_args()
    pc = privada(args.pc_ip)
    clientes = [privada(t) for t in args.telefono_ip]
    if pc in clientes or not all(1024 <= n <= 65535 for n in (args.puerto, args.backend_puerto)):
        p.error('IPs diferentes y puertos entre 1024 y 65535 requeridos')
    servidor = Servidor(pc, clientes, puerto=args.puerto, backend=args.backend_puerto)
    print(f'Demo local: {pc}:{args.puerto} -> 127.0.0.1:{args.backend_puerto}. Sólo clientes indicados; MySQL no expuesto.', flush=True)
    try:
        servidor.serve_forever(poll_interval=.5)
    except KeyboardInterrupt:
        pass
    finally:
        servidor.server_close()


if __name__ == '__main__':
    main()
