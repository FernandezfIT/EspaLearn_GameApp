"""Genera INSERT aditivo para demo; no conecta a MySQL ni publica el catálogo final.
Uso: python scripts/generar_catalogo_demo.py --provisional-60 [--check]
La excepción provisional es explícita: no debilita validar_catalogo.py --publicable (150).
"""
import argparse
import hashlib
import json
from pathlib import Path
from validar_catalogo import ROOT, validar

VERSION = 'provisional-60-v1'
DESTINO = Path('backend/recorridos/src/main/resources/db/demo/V10__catalogo_provisional_sesenta.sql')


def cargar_publicacion(root=ROOT):
    # Entrada congelada al activar V10. Cambiar estado/editorial futuro no reescribe una migración aplicada.
    folder = Path(root)/'contenido/publicaciones/provisional-60-v1'
    return tuple(json.loads((folder/name).read_text(encoding='utf-8')) for name in ('catalogo.json', 'arte.json'))


def generar(documento, manifiesto, root=ROOT, provisional=False):
    errores = validar(documento, manifiesto, root, publicable=not provisional)
    if errores:
        raise ValueError('; '.join(errores))
    if not provisional:
        raise ValueError('Este generador sólo habilita una demo provisional explícita, no la publicación final.')
    if len(documento['palabras']) != 60:
        raise ValueError('La versión provisional-60-v1 exige exactamente 60 fichas revisadas.')
    def literal(value):
        return 'CONVERT(0x'+value.encode('utf-8').hex()+' USING utf8mb4)'
    huella = hashlib.sha256(json.dumps(documento, ensure_ascii=False, sort_keys=True,
                                      separators=(',', ':')).encode('utf-8')).hexdigest()
    filas = []
    for p in sorted(documento['palabras'], key=lambda p: p['palabraId']):
        a, b = p['opciones']
        valores = [p['palabraId'], VERSION, p['textoEspanol'], p['apoyoTurco'], p['explicacion'],
                   p['imagenClave'], a['id'], a['textoEspanol'], b['id'], b['textoEspanol'], p['respuestaEsperadaId']]
        filas.append('('+','.join(map(literal, valores))+')')
    return (f'-- PROVISIONAL: 60 fichas, no el catálogo final de 150. Sólo perfil demo.\n'
            f'-- Generado desde inventario-v1.json; SHA-256 canónico: {huella}\n'
            '-- INSERT aditivo: no modifica cartas antiguas, recorridos, cierres, feedback ni presupuesto.\n'
            '-- Los paquetes editoriales NO asignan tríos; el servidor sortea al iniciar.\n'
            'INSERT INTO palabras (palabra_id,version_catalogo,texto_espanol,apoyo_turco,explicacion,'
            'imagen_clave,opcion_uno_id,opcion_uno_texto,opcion_dos_id,opcion_dos_texto,respuesta_esperada_id) VALUES\n'
            + ',\n'.join(filas)+';\n')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--provisional-60', action='store_true', required=True)
    parser.add_argument('--check', action='store_true', help='Sólo comprueba el SQL retenido; no escribe.')
    args = parser.parse_args()
    try:
        sql = generar(*cargar_publicacion(), provisional=args.provisional_60)
        path = ROOT/DESTINO
        if args.check:
            if not path.is_file() or path.read_text(encoding='utf-8') != sql:
                raise ValueError('La migración retenida no corresponde al inventario revisado.')
            print('SQL provisional consistente; ninguna base modificada.')
        else:
            path.write_text(sql, encoding='utf-8', newline='\n')
            print('Generado:', DESTINO, '· NO aplicado a ninguna base.')
        return 0
    except (OSError, ValueError, TypeError) as error:
        print('No se generó/validó la migración:', error)
        return 1


if __name__ == '__main__':
    raise SystemExit(main())
