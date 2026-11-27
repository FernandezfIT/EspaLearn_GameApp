"""Control offline del inventario editorial; no migra MySQL ni certifica traducciones.

Uso: python scripts/validar_catalogo.py [--publicable]
Carga sólo los lotes declarados en contenido/inventario-v1.json.
El modo publicable exige 150 entradas y lotes de tres; un inventario parcial NO alcanza la meta.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import unicodedata
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parents[1]
CAMPOS = ('palabraId', 'textoEspanol', 'apoyoTurco', 'explicacion', 'imagenClave', 'respuestaEsperadaId')


def validar(documento, manifiesto, root=ROOT, publicable=False):
    errores = []
    if not isinstance(documento, dict) or not isinstance(manifiesto, dict):
        return ['Documento y manifiesto deben ser objetos JSON.']
    palabras = documento.get('palabras')
    imagenes = manifiesto.get('imagenes')
    if not isinstance(palabras, list) or not palabras or not isinstance(imagenes, list):
        return ['Se requieren listas de palabras e imágenes.']
    version = documento.get('versionCatalogo')
    if not isinstance(version, str) or not re.fullmatch(r'[a-z0-9-]{1,40}', version):
        errores.append('Versión de catálogo inválida.')
    if publicable:
        if len(palabras) != 150: errores.append('Publicación EV3 exige exactamente 150 palabras.')
        if len(palabras) % 3: errores.append('El total debe permitir lotes completos de tres.')
    if not isinstance(documento.get('validacionPedagogica'), bool):
        errores.append('Declarar separadamente la existencia o ausencia de validación pedagógica.')
    if manifiesto.get('licencia') != 'CC-BY-SA-4.0': errores.append('Licencia gráfica inesperada.')
    commit = manifiesto.get('commit', '')
    if not isinstance(commit, str) or not re.fullmatch(r'[0-9a-f]{40}', commit):
        errores.append('El arte debe fijarse a un commit, no a una rama mutable.')
    root = Path(root).resolve()
    referencia = documento.get('verificacion')
    if not isinstance(referencia, str) or not (root/referencia).resolve().is_relative_to(root) or not (root/referencia).is_file():
        errores.append('Falta la referencia retenida de verificación independiente.')
    mapeo = root/'app/src/main/java/com/example/espalearn/ui/mapping/IlustracionOpenMojiUi.kt'
    registro = mapeo.read_text(encoding='utf-8') if mapeo.is_file() else ''
    creditos_path = root/'app/src/main/res/raw/openmoji_creditos.txt'
    creditos = creditos_path.read_text(encoding='utf-8') if creditos_path.is_file() else ''
    licencia = root/'app/src/main/res/raw/openmoji_license.txt'
    if not licencia.is_file() or licencia.stat().st_size < 10000:
        errores.append('Falta el texto de licencia distribuido con la app.')
    url_licencia = manifiesto.get('urlLicencia')
    if not creditos or not isinstance(url_licencia, str) or not url_licencia or url_licencia not in creditos:
        errores.append('Faltan créditos y URL de licencia consultables en la app.')
    por_clave = {}
    for arte in imagenes:
        if not isinstance(arte, dict):
            errores.append('Metadatos de imagen inválidos.'); continue
        clave = arte.get('imagenClave')
        if not isinstance(clave, str) or clave in por_clave:
            errores.append('Clave de imagen duplicada o inválida.'); continue
        por_clave[clave] = arte
        archivo = arte.get('archivo')
        if not isinstance(archivo, str):
            errores.append(f'{clave}: falta archivo.'); continue
        path = (root/archivo).resolve()
        if not path.is_relative_to(root) or not path.is_file():
            errores.append(f'{clave}: archivo ausente o fuera del proyecto.'); continue
        data = path.read_bytes()
        if hashlib.sha256(data).hexdigest() != arte.get('sha256'):
            errores.append(f'{clave}: SHA-256 no coincide.')
        if len(data) < 24 or data[:8] != b'\x89PNG\r\n\x1a\n' or struct.unpack('>II', data[16:24]) != (618, 618):
            errores.append(f'{clave}: PNG original 618x618 inválido.')
        esperado = f'https://raw.githubusercontent.com/hfg-gmuend/openmoji/{commit}/color/618x618/{arte.get("codigo")}.png'
        if arte.get('urlOriginal') != esperado: errores.append(f'{clave}: procedencia no fijada al original.')
        autor = arte.get('autor')
        if not isinstance(autor, str) or not autor or unicodedata.normalize('NFC', autor) not in unicodedata.normalize('NFC', creditos):
            errores.append(f'{clave}: falta atribución de autor.')
        codigo = arte.get('codigo')
        if not isinstance(codigo, str) or f'({codigo})' not in creditos:
            errores.append(f'{clave}: falta código gráfico en créditos.')
        patron = rf'"{re.escape(clave)}",\s*R\.drawable\.{re.escape(path.stem)}\b'
        if not re.search(patron, registro): errores.append(f'{clave}: falta mapping Android explícito.')
    ids = set(); textos = set()
    for palabra in palabras:
        if not isinstance(palabra, dict):
            errores.append('Ficha de palabra inválida.'); continue
        if any(not isinstance(palabra.get(k), str) or not palabra[k].strip() for k in CAMPOS):
            errores.append('Ficha con campos obligatorios ausentes.'); continue
        id_ = palabra['palabraId']
        if not re.fullmatch(r'[a-z][a-z0-9_]{0,79}', id_) or id_ in ids:
            errores.append(f'{id_}: ID inválido o duplicado.')
        ids.add(id_)
        if palabra['textoEspanol'].casefold() in textos: errores.append(f'{id_}: palabra visible duplicada.')
        textos.add(palabra['textoEspanol'].casefold())
        for k in CAMPOS:
            value = palabra[k]
            if value != unicodedata.normalize('NFC', value) or any(ord(c) < 32 for c in value):
                errores.append(f'{id_}: {k} debe ser NFC y de una línea.')
        if len(palabra['textoEspanol']) > 100 or len(palabra['explicacion']) > 240:
            errores.append(f'{id_}: texto demasiado largo.')
        opciones = palabra.get('opciones')
        if not isinstance(opciones, list) or len(opciones) != 2 or any(
                not isinstance(o, dict) or not isinstance(o.get('id'), str) or not o['id'] or
                not isinstance(o.get('textoEspanol'), str) or not o['textoEspanol'].strip() for o in opciones):
            errores.append(f'{id_}: se requieren dos opciones completas.'); continue
        if len({o['id'] for o in opciones}) != 2 or len({o['textoEspanol'].casefold() for o in opciones}) != 2:
            errores.append(f'{id_}: opciones duplicadas.')
        correctas = [o for o in opciones if o['id'] == palabra['respuestaEsperadaId']]
        if len(correctas) != 1 or correctas[0]['textoEspanol'] != palabra['textoEspanol']:
            errores.append(f'{id_}: la respuesta esperada no corresponde a la palabra.')
        if palabra['imagenClave'] not in por_clave: errores.append(f'{id_}: imagen no registrada.')
        fuentes = palabra.get('fuentes')
        hosts = {urlparse(u).hostname for u in fuentes if isinstance(u, str) and u.startswith('https://')} if isinstance(fuentes, list) else set()
        if not {'dle.rae.es', 'sozluk.gov.tr'}.issubset(hosts): errores.append(f'{id_}: falta evidencia DLE/TDK.')
        if palabra.get('revisionLexica') != 'cotejo_dle_tdk' or palabra.get('revisionVisual') != 'inspeccion_tecnica':
            errores.append(f'{id_}: revisión léxica o visual pendiente.')
    for palabra in palabras:
        if isinstance(palabra, dict) and isinstance(palabra.get('opciones'), list):
            for opcion in palabra['opciones']:
                if isinstance(opcion, dict) and isinstance(opcion.get('textoEspanol'), str) and opcion['textoEspanol'].casefold() not in textos:
                    errores.append('Una opción no pertenece al vocabulario del inventario.')
    return errores


def _ruta_interna(root, referencia):
    if not isinstance(referencia, str) or not referencia or Path(referencia).is_absolute():
        raise ValueError('Referencia editorial relativa inválida.')
    path = (root/referencia).resolve()
    if not path.is_relative_to(root):
        raise ValueError('Referencia editorial fuera del proyecto.')
    if not path.is_file():
        raise ValueError(f'Falta referencia editorial existente: {referencia}')
    return path


def _leer_objeto(path):
    value = json.loads(path.read_text(encoding='utf-8'))
    if not isinstance(value, dict):
        raise ValueError(f'Se requiere objeto JSON: {path.name}')
    return value


def cargar(root=ROOT):
    """Agrega lotes explícitos sin editar originales, deduplicar ni sortear fichas.

    La integridad del contenido agregado sigue siendo responsabilidad de validar().
    Las referencias y los metadatos compartidos se comprueban antes de combinar.
    """
    root = Path(root).resolve()
    inventario = _leer_objeto(_ruta_interna(root, 'contenido/inventario-v1.json'))
    lotes = inventario.get('lotes')
    if not isinstance(lotes, list) or not lotes:
        raise ValueError('Se requiere una lista no vacía de lotes editoriales.')
    if not isinstance(inventario.get('validacionPedagogica'), bool):
        raise ValueError('El inventario debe declarar su validación pedagógica.')
    _ruta_interna(root, inventario.get('verificacion'))
    documento = {k: inventario.get(k) for k in (
        'versionCatalogo', 'estado', 'validacionPedagogica', 'verificacion')}
    documento['palabras'] = []
    manifiesto = None
    usadas = set()
    revisiones = []
    comunes = ('proyecto', 'version', 'commit', 'licencia', 'urlLicencia', 'modificaciones')
    for lote in lotes:
        if not isinstance(lote, dict):
            raise ValueError('Cada lote debe declarar catálogo y arte.')
        paths = [_ruta_interna(root, lote.get(k)) for k in ('catalogo', 'arte')]
        if paths[0] == paths[1] or any(path in usadas for path in paths):
            raise ValueError('Referencia de lote repetida; no se permite inflar el inventario.')
        usadas.update(paths)
        palabras, arte = (_leer_objeto(path) for path in paths)
        if not isinstance(palabras.get('palabras'), list) or not palabras['palabras'] or not isinstance(arte.get('imagenes'), list) or not arte['imagenes']:
            raise ValueError('Cada lote requiere listas no vacías de palabras e imágenes.')
        if not isinstance(palabras.get('validacionPedagogica'), bool):
            raise ValueError('Cada lote debe declarar su validación pedagógica.')
        _ruta_interna(root, palabras.get('verificacion'))
        revisiones.append(palabras['validacionPedagogica'])
        documento['palabras'].extend(palabras['palabras'])
        if manifiesto is None:
            manifiesto = {k: arte.get(k) for k in comunes}
            manifiesto['imagenes'] = []
        elif any(arte.get(k) != manifiesto.get(k) for k in comunes):
            raise ValueError('Los lotes deben compartir proyecto, versión, commit y licencia gráfica.')
        manifiesto['imagenes'].extend(arte['imagenes'])
    if documento['validacionPedagogica'] != all(revisiones):
        raise ValueError('La validación pedagógica global no coincide con la de sus lotes.')
    return documento, manifiesto


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--publicable', action='store_true')
    args = parser.parse_args()
    try:
        doc, manifest = cargar()
        errores = validar(doc, manifest, publicable=args.publicable)
    except (OSError, ValueError, TypeError) as error:
        print('No se pudo validar:', error); return 1
    if errores:
        print('\n'.join('- '+e for e in errores)); return 1
    print(f'Control editorial correcto: {len(doc["palabras"])} fichas. No se activó ni modificó ningún catálogo.')
    print('Las comprobaciones automáticas NO prueban corrección lingüística ni validación pedagógica.')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
