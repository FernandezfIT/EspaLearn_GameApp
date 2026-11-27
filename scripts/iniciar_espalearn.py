"""Iniciador local Windows/Linux: MySQL persistente + Spring + acceso LAN.

No requiere editar código, Maven global, ADB, rutas personales o una IP fija.
Sólo controla los procesos que crea; nunca mata un servidor previo ni borra volúmenes.
La clave Groq se pide oculta y sólo pasa al entorno de Java, no a archivos/argumentos.
"""
from __future__ import annotations

import argparse
import getpass
import hashlib
import ipaddress
import json
import os
from pathlib import Path
import secrets
import shutil
import signal
import socket
import subprocess
import sys
import time
import urllib.request

from servidor_demo_lan import privada

RAIZ = Path(__file__).resolve().parents[1]
HTTP = urllib.request.build_opener(urllib.request.ProxyHandler({}))


class ErrorDemo(RuntimeError):
    """Error público: nunca incluir valores de credenciales en este mensaje."""


def entorno_limpio():
    # No heredar una activación o credencial Groq de otro terminal.
    return {k: v for k, v in os.environ.items() if not k.startswith(('GROQ_', 'SPRING_', 'SERVER_', 'DB_', 'MYSQL_', 'ESPALEARN_'))
            and k not in {'JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS'}}


def capturar(cmd, *, cwd=RAIZ, timeout=30, env=None):
    r = subprocess.run(cmd, cwd=cwd, env=entorno_limpio() if env is None else env,
                       capture_output=True, timeout=timeout)
    if r.returncode:
        # Docker config puede incluir secretos: no volcar stdout/stderr/entorno al fallar.
        raise ErrorDemo('Falló una herramienta local. Revisa Docker/JDK y la configuración; no publiques secretos.')
    return r.stdout.decode('utf-8-sig').strip()


def requisitos():
    if sys.version_info < (3, 10):
        raise ErrorDemo('Se requiere Python 3.10 o posterior.')
    for nombre in ('java', 'javac', 'docker'):
        if not shutil.which(nombre):
            raise ErrorDemo(f'Falta {nombre} en PATH. Instala JDK 21+ y Docker con Compose; reabre el terminal.')
    # Validar compilador y runtime: podrían venir de instalaciones diferentes.
    comandos = [['javac', '-version'], ['java', '--version']]
    if os.environ.get('JAVA_HOME'):
        ejecutable = Path(os.environ['JAVA_HOME']) / 'bin' / ('java.exe' if os.name == 'nt' else 'java')
        if not ejecutable.is_file():
            raise ErrorDemo('JAVA_HOME no apunta a un JDK válido. Corrígelo y reabre el terminal.')
        comandos.append([str(ejecutable), '--version'])
    for comando in comandos:
        version = capturar(comando)
        try:
            if int(version.split()[1].split('.')[0]) < 21:
                raise ValueError()
        except (ValueError, IndexError):
            raise ErrorDemo('Se requiere JDK 21 o posterior en PATH/JAVA_HOME.') from None
    capturar(['docker', 'compose', 'version'])
    if capturar(['docker', 'info', '--format', '{{.OSType}}']) != 'linux':
        raise ErrorDemo('Selecciona contenedores Linux en Docker Desktop.')


def puerto_libre(ip, puerto):
    try:
        with socket.socket() as s:
            s.bind((ip, puerto))
    except OSError:
        raise ErrorDemo(f'{ip}:{puerto} no está disponible. No se detuvo ningún proceso. '
                        'Cierra su iniciador anterior o revisa la IP; no desinstales la app.') from None


def salud(puerto):
    with HTTP.open(f'http://127.0.0.1:{puerto}/api/v1/catalogo?version=catalogo-150-v1', timeout=3) as r:
        d = json.load(r)
    return d.get('versionCatalogo') == 'catalogo-150-v1' and len(d.get('palabras', [])) == 150


def esperar(proceso, listo, segundos=100):
    fin = time.monotonic() + segundos
    while time.monotonic() < fin:
        if proceso.poll() is not None:
            raise ErrorDemo('El proceso local terminó antes de estar listo. Revisa el registro local, sin compartir claves.')
        try:
            if listo():
                return
        except (OSError, ValueError):
            pass
        time.sleep(.5)
    raise ErrorDemo('El servicio no respondió a tiempo. No se borraron datos ni se reinició un proceso ajeno.')


def detener(proceso):
    if proceso is not None and proceso.poll() is None:
        proceso.terminate()
        try:
            proceso.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proceso.kill()
            proceso.wait(timeout=5)


class Demo:
    """Parámetros alternos son para comprobación aislada, no otra identidad de aprendiz."""
    def __init__(self, *, raiz=RAIZ, proyecto='espalearn', servicio='mysql', base='espalearn',
                 archivo_env=None, backend=8080, lan=8081, runtime=None):
        self.raiz = Path(raiz)
        self.proyecto, self.servicio, self.base = proyecto, servicio, base
        self.archivo_env = Path(archivo_env) if archivo_env else self.raiz / 'infra/.env'
        self.backend, self.lan = backend, lan
        self.runtime = Path(runtime) if runtime else self.raiz / '.espalearn-local'
        self.java = self.proxy = None
        self.registros = []

    def compose(self, *args):
        perfil = ['--profile', 'test'] if self.servicio == 'mysql-test' else []
        return ['docker', 'compose', '--project-name', self.proyecto, '--env-file', str(self.archivo_env),
                '-f', str(self.raiz / 'infra/compose.yaml'), *perfil, *args]

    def preparar_mysql(self):
        if not self.archivo_env.exists():
            # Una base existente SIN sus credenciales no es una instalación nueva.
            volumen = subprocess.run(['docker', 'volume', 'inspect', f'{self.proyecto}_mysql-data'],
                                     stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, env=entorno_limpio())
            if volumen.returncode == 0:
                raise ErrorDemo('Existe un volumen MySQL pero falta infra/.env. Recupera las credenciales; no se reemplazan ni se borra la base.')
            self.archivo_env.parent.mkdir(parents=True, exist_ok=True)
            with os.fdopen(os.open(self.archivo_env, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), 'w') as f:
                f.write(f'MYSQL_PASSWORD={secrets.token_hex(24)}\nMYSQL_ROOT_PASSWORD={secrets.token_hex(32)}\nMYSQL_PORT=3307\nMYSQL_TEST_PORT=3308\n')
        config = json.loads(capturar(self.compose('config', '--format', 'json')))
        e = config['services'][self.servicio]['environment']
        if any(not e.get(k) or 'REEMPLAZAR' in e[k] for k in ('MYSQL_PASSWORD', 'MYSQL_ROOT_PASSWORD')):
            raise ErrorDemo('infra/.env contiene placeholders. Pon contraseñas locales válidas, sin compartirlas.')
        # Si el contenedor ya está sano no se recrea, reconfigura ni reinicia.
        contenedor = capturar(self.compose('ps', '-q', self.servicio))
        sano = contenedor and capturar(['docker', 'inspect', '--format',
                                       '{{if .State.Health}}{{.State.Health.Status}}{{end}}', contenedor]) == 'healthy'
        if not sano:
            print('Iniciando MySQL persistente (sin borrar volúmenes)...', flush=True)
            capturar(self.compose('up', '-d', '--wait', '--wait-timeout', '180', self.servicio), timeout=210)
        puerto = int(config['services'][self.servicio]['ports'][0]['published'])
        self.db = {'DB_URL': f'jdbc:mysql://127.0.0.1:{puerto}/{self.base}?connectionTimeZone=UTC',
                   'DB_USER': e['MYSQL_USER'], 'MYSQL_PASSWORD': e['MYSQL_PASSWORD']}

    def construir(self):
        backend = self.raiz / 'backend/recorridos'
        entradas = [backend / 'pom.xml', backend / '.mvn/wrapper/maven-wrapper.properties',
                    *sorted((backend / 'src/main').rglob('*'))]
        huella = hashlib.sha256()
        for p in entradas:
            if p.is_file():
                huella.update(p.relative_to(backend).as_posix().encode())
                huella.update(p.read_bytes())
        self.runtime.mkdir(parents=True, exist_ok=True)
        marca = self.runtime / 'build.json'
        if marca.exists():
            anterior = json.loads(marca.read_text(encoding='utf-8'))
            jar = self.runtime / anterior['jar']
            if anterior['fuentes'] == huella.hexdigest() and jar.exists() and hashlib.sha256(jar.read_bytes()).hexdigest() == anterior['sha256']:
                self.jar = jar
                return
        print('Empaquetando Spring con Maven Wrapper (sin ejecutar suites de pruebas)...', flush=True)
        comando = (['cmd.exe', '/d', '/c', 'mvnw.cmd'] if os.name == 'nt' else ['sh', './mvnw'])
        with (self.runtime / 'compilacion.log').open('wb') as f:
            resultado = subprocess.run([*comando, '--batch-mode', '--no-transfer-progress', '-DskipTests', 'clean', 'package'],
                                       cwd=backend, env=entorno_limpio(), stdout=f, stderr=subprocess.STDOUT)
        if resultado.returncode:
            raise ErrorDemo('No se pudo empaquetar Spring. Revisa .espalearn-local/compilacion.log y JDK/JAVA_HOME.')
        origen = backend / 'target/recorridos-0.1.0-SNAPSHOT.jar'
        sha = hashlib.sha256(origen.read_bytes()).hexdigest()
        self.jar = self.runtime / f'recorridos-{sha}.jar'
        if not self.jar.exists():
            shutil.copy2(origen, self.jar)
        marca.write_text(json.dumps({'fuentes': huella.hexdigest(), 'jar': self.jar.name, 'sha256': sha}) + '\n', encoding='utf-8')

    def iniciar_java(self, *, ia=False, clave='', intentos=12):
        if ia and (not clave or any(ord(c) <= 32 or ord(c) >= 127 for c in clave)):
            raise ErrorDemo('IA seleccionada sin una clave válida. No se inicia ni se guarda esa clave.')
        if not 1 <= intentos <= 12:
            raise ErrorDemo('El límite de demo debe estar entre 1 y 12 intentos por día UTC.')
        puerto_libre('127.0.0.1', self.backend)
        e = entorno_limpio()
        e.update(self.db)
        e.update({'GROQ_ENABLED': str(ia).lower(), 'GROQ_API_KEY': clave if ia else '',
                  'GROQ_MODEL': 'openai/gpt-oss-20b', 'GROQ_DAILY_REQUESTS': str(intentos),
                  'GROQ_DAILY_TOKENS': '4096', 'GROQ_RESERVE_TOKENS': '512',
                  'GROQ_MAX_COMPLETION_TOKENS': '256', 'GROQ_TIMEOUT_MS': '4000'})
        f = (self.runtime / f'spring-{time.time_ns()}.log').open('wb')
        self.registros.append(f)
        self.java = subprocess.Popen(['java', '-jar', str(self.jar), '--spring.profiles.active=demo',
                                      '--server.address=127.0.0.1', f'--server.port={self.backend}'],
                                     cwd=self.raiz, env=e, stdout=f, stderr=subprocess.STDOUT)
        esperar(self.java, lambda: salud(self.backend))
        print(f'Spring listo en loopback. Groq: {"ACTIVADO" if ia else "APAGADO"}. Catálogo: 150.', flush=True)

    def iniciar_proxy(self, pc, clientes):
        puerto_libre(pc, self.lan)
        cmd = [sys.executable, str(self.raiz / 'scripts/servidor_demo_lan.py'), '--pc-ip', pc,
               '--backend-puerto', str(self.backend), '--puerto', str(self.lan)]
        for ip in clientes:
            cmd += ['--telefono-ip', ip]
        self.proxy = subprocess.Popen(cmd, cwd=self.raiz, env=entorno_limpio())
        def listo():
            with HTTP.open(f'http://{pc}:{self.lan}/salud-demo', timeout=3) as r:
                return json.load(r).get('estado') == 'LISTO'
        esperar(self.proxy, listo, segundos=15)

    def cerrar(self):
        detener(self.proxy)
        detener(self.java)
        for f in self.registros:
            f.close()
        # MySQL se conserva y no se detiene: puede ser compartido con otro consumidor.


def configurar_firewall(pc, clientes):
    if os.name != 'nt':
        print('Si el firewall Linux está activo, autoriza sólo TCP8081 desde los clientes indicados (ver README).')
        return
    if input('¿Crear/actualizar la regla Windows limitada a estas IPs? Requiere UAC [s/N]: ').strip().lower() != 's':
        print('No se cambia el firewall. Una regla previa puede no corresponder a esta red.')
        return
    # Datos validados; la clave Groq NUNCA aparece en este comando elevado.
    script = RAIZ / 'scripts/firewall_demo_local.ps1'
    # Literales PowerShell escapados, incluidos nombres/rutas con espacios o apóstrofos.
    def ps(s):
        return "'" + str(s).replace("'", "''") + "'"
    argumentos = f'-NoProfile -ExecutionPolicy Bypass -File "{script}" -Accion Crear -IpPc {pc} -IpTelefono {",".join(clientes)} -Python "{sys.executable}"'
    comando = f'$p=Start-Process powershell.exe -Verb RunAs -Wait -PassThru -ArgumentList {ps(argumentos)};exit $p.ExitCode'
    capturar(['powershell.exe', '-NoProfile', '-Command', comando], timeout=120)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--comprobar', action='store_true', help='Sólo comprobar herramientas; no iniciar ni configurar nada')
    parser.add_argument('--pc-ip', help='Preselección no secreta de IPv4 del PC')
    parser.add_argument('--telefono-ip', action='append', help='Preselección no secreta; repetir para varios teléfonos')
    parser.add_argument('--sin-groq', action='store_true', help='Elegir explícitamente modo sin IA, sin pedir clave')
    parser.add_argument('--sin-configurar-firewall', action='store_true', help='Conservar reglas existentes; comprobar antes que correspondan a esta red')
    args = parser.parse_args()
    demo = Demo()
    estado_propio = False
    try:
        requisitos()
        if args.comprobar:
            print('Python/JDK/Docker/Compose disponibles. No se iniciaron servicios ni se comprobó Groq.')
            return
        # Antes de MySQL/build/UAC: nunca adoptar ni matar servicios existentes a ciegas.
        puerto_libre('127.0.0.1', 8080)
        pc = privada(args.pc_ip or input('IPv4 del PC en tu red (sin http ni puerto): ').strip())
        ips = args.telefono_ip or input('IPv4 de teléfono(s) autorizado(s), separadas por coma: ').split(',')
        clientes = list(dict.fromkeys(privada(x.strip()) for x in ips))
        if pc in clientes:
            raise ErrorDemo('La IP del teléfono debe ser distinta de la del PC.')
        puerto_libre(pc, 8081)
        print('\n1. Sin Groq: refuerzo local (predeterminado).\n2. Con Groq: requiere Internet, clave propia y cuota disponible.')
        opcion = '1' if args.sin_groq else input('Modo [1/2, predeterminado 1]: ').strip() or '1'
        if opcion not in {'1', '2'}:
            raise ErrorDemo('Selecciona 1 o 2; no se activa IA por una entrada inválida.')
        ia = opcion == '2'
        intentos = 12
        if ia:
            intentos = int(input('Máximo TOTAL de intentos/día UTC [1-12, predeterminado 12]: ').strip() or '12')
            if not 1 <= intentos <= 12:
                raise ErrorDemo('El límite debe estar entre 1 y 12. No se reinicia el contador al arrancar.')
        demo.preparar_mysql()
        demo.construir()
        if args.sin_configurar_firewall:
            print('Se conserva el firewall existente, sin modificarlo; debe corresponder a las IPs actuales.')
        else:
            configurar_firewall(pc, clientes)
        clave = ''
        if ia:
            if not sys.stdin.isatty():
                raise ErrorDemo('Introduce la clave desde un terminal local interactivo; nunca por argumentos, tuberías o chat.')
            print('Clave sólo en memoria/entorno del servidor; no se guarda. Sin reintentos automáticos.')
            clave = getpass.getpass('Clave Groq (entrada oculta): ').strip()
        demo.iniciar_java(ia=ia, clave=clave, intentos=intentos)
        clave = ''
        demo.iniciar_proxy(pc, clientes)
        estado = {'estado': 'LISTO', 'pidIniciador': os.getpid(), 'pidSpring': demo.java.pid,
                  'pidAcceso': demo.proxy.pid, 'groqConfigurado': ia, 'pc': pc, 'clientes': clientes,
                  'catalogo': 150, 'jarSha256': hashlib.sha256(demo.jar.read_bytes()).hexdigest()}
        (demo.runtime / 'estado.json').write_text(json.dumps(estado, ensure_ascii=False) + '\n', encoding='utf-8')
        estado_propio = True
        print(f'\nEn Android: Servidor local → {pc} → Guardar y conectar. No necesitas USB para jugar.')
        print('Deja esta ventana abierta. Ctrl+C apaga este Spring y el acceso LAN; conserva MySQL/datos.')
        print('Para cambiar Groq: Ctrl+C y vuelve a iniciar eligiendo 1 o 2, entre operaciones de la app.')
        while True:
            if demo.java.poll() is not None or demo.proxy.poll() is not None:
                raise ErrorDemo('Terminó un proceso de la demo; se cerrarán sólo los procesos de este iniciador.')
            time.sleep(1)
    except KeyboardInterrupt:
        print('\nCerrando procesos propios; se conservan los datos...')
    except (ErrorDemo, ValueError, OSError, subprocess.SubprocessError) as e:
        # No imprimir errores externos que pudieran contener configuración sensible.
        print(f'No se inició/completó la demo: {e if isinstance(e, ErrorDemo) else "revisa entrada, dependencias y registros locales"}', file=sys.stderr)
        return 1
    finally:
        demo.cerrar()
        if estado_propio:
            estado['estado'] = 'CERRADO'
            (demo.runtime / 'estado.json').write_text(json.dumps(estado, ensure_ascii=False) + '\n', encoding='utf-8')
    return 0


if __name__ == '__main__':
    def salir(*_):
        raise KeyboardInterrupt()
    signal.signal(signal.SIGTERM, salir)
    if hasattr(signal, 'SIGHUP'):
        signal.signal(signal.SIGHUP, salir)
    sys.exit(main())
