"""SQL aditivo del catálogo completo en demo, nunca conexión SQL ni aprobación pedagógica.
Entradas congeladas en publicaciones/catalogo-150-v1. No reescribir V10 ni SQL existente distinto.
Uso: python scripts/generar_catalogo_150.py --escribir | --check
"""
import argparse
import hashlib
import json
from pathlib import Path
from validar_catalogo import ROOT, validar

VERSION = 'catalogo-150-v1'
DESTINO = Path('backend/recorridos/src/main/resources/db/demo/V11__catalogo_ciento_cincuenta.sql')


def cargar_publicacion(root=ROOT):
    folder = Path(root)/'contenido/publicaciones/catalogo-150-v1'
    return tuple(json.loads((folder/name).read_text(encoding='utf-8')) for name in ('catalogo.json','arte.json'))


def generar(documento, arte, root=ROOT):
    errores = validar(documento, arte, root, publicable=True)
    if errores:
        raise ValueError('; '.join(errores))
    if documento.get('versionCatalogo') != 'editorial-150-v1':
        raise ValueError('Se exige la entrada editorial-150-v1 congelada y revisada.')
    def literal(value):
        return 'CONVERT(0x'+value.encode('utf-8').hex()+' USING utf8mb4)'
    digest = hashlib.sha256(json.dumps(documento, ensure_ascii=False, sort_keys=True,
                                     separators=(',',':')).encode('utf-8')).hexdigest()
    rows = []
    for p in sorted(documento['palabras'], key=lambda p: p['palabraId']):
        a,b = p['opciones']
        values = [p['palabraId'],VERSION,p['textoEspanol'],p['apoyoTurco'],p['explicacion'],p['imagenClave'],
                  a['id'],a['textoEspanol'],b['id'],b['textoEspanol'],p['respuestaEsperadaId']]
        rows.append('('+','.join(map(literal,values))+')')
    return (f'-- Catálogo completo de 150 fichas en perfil demo; no certificación nativa/pedagógica.\n'
            f'-- Entrada congelada publicaciones/catalogo-150-v1; SHA-256 canónico: {digest}\n'
            '-- INSERT aditivo: las versiones/historias anteriores se conservan, sin reescribir V10.\n'
            '-- Los paquetes editoriales no asignan tríos; el servidor sortea al iniciar.\n'
            'INSERT INTO palabras (palabra_id,version_catalogo,texto_espanol,apoyo_turco,explicacion,'
            'imagen_clave,opcion_uno_id,opcion_uno_texto,opcion_dos_id,opcion_dos_texto,respuesta_esperada_id) VALUES\n'
            + ',\n'.join(rows)+';\n')


def guardar_nueva(path, sql):
    path = Path(path)
    if path.exists():
        if path.read_text(encoding='utf-8') != sql:
            raise ValueError('Migración existente distinta: no se sobrescribe; crear otra versión.')
        return False
    with path.open('x',encoding='utf-8',newline='\n') as f:
        f.write(sql)
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--escribir',action='store_true')
    mode.add_argument('--check',action='store_true')
    args = parser.parse_args()
    try:
        sql = generar(*cargar_publicacion())
        path = ROOT/DESTINO
        if args.check:
            if not path.is_file() or path.read_text(encoding='utf-8') != sql:
                raise ValueError('SQL retenido distinto de entrada congelada.')
            print('SQL150 consistente; ninguna base modificada.')
        else:
            nueva = guardar_nueva(path,sql)
            print('Generada' if nueva else 'Ya idéntica, no reescrita',DESTINO,'· NO aplicada.')
        return 0
    except (OSError,ValueError,TypeError) as error:
        print('No se generó/validó SQL150:',error)
        return 1


if __name__=='__main__':
    raise SystemExit(main())
