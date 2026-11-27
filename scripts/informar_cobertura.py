"""Cobertura de lógica por SourceFile, no por clases cargadas ni por número de tests.

Consume XML JaCoCo completo (incluidas clases no ejecutadas). El manifiesto fija
antes de medir las exclusiones; fuentes nuevas se incluyen por defecto. Nunca
modifica fuentes, datos de ejecución, XML, pruebas ni la demo.
"""
import argparse
import hashlib
import html
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MANIFIESTO = Path('cobertura/alcance-logica-v1.json')
PREFIJO = 'com/example/espalearn/'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def alcance(root=ROOT):
    config = json.loads((root / MANIFIESTO).read_text(encoding='utf-8'))
    base = root / config['raizFuentes']
    archivos = {p.relative_to(base).as_posix(): p for p in base.rglob('*')
                if p.suffix in ('.kt', '.java')}
    excluidos = config['exclusiones']
    if set(excluidos) - archivos.keys():
        raise ValueError('Exclusiones sin fuente existente: ' + str(sorted(set(excluidos) - archivos.keys())))
    if any(not motivo.strip() for motivo in excluidos.values()):
        raise ValueError('Cada exclusión necesita justificación')
    if config['minimoLineasPorCiento'] != 80:
        raise ValueError('Criterio v1 acordado: 80%, no cambiar el umbral silenciosamente')
    return config, {k: v for k, v in archivos.items() if k not in excluidos}


def analizar(xml, tipo, root=ROOT):
    config, archivos = alcance(root)
    documento = ET.parse(xml).getroot()
    fuentes = {}
    for paquete in documento.findall('package'):
        for fuente in paquete.findall('sourcefile'):
            completo = paquete.attrib['name'] + '/' + fuente.attrib['name']
            if not completo.startswith(PREFIJO):
                continue
            nombre = completo[len(PREFIJO):]
            if nombre not in archivos:
                continue  # UI/ejemplos explícitos o fuentes generadas ajenas al manifiesto.
            if nombre in fuentes:
                raise ValueError('Fuente duplicada en XML: ' + nombre)
            contadores = {c.attrib['type']: {'cubiertas': int(c.attrib['covered']),
                                           'noCubiertas': int(c.attrib['missed'])}
                          for c in fuente.findall('counter')}
            for valor in contadores.values():
                if min(valor.values()) < 0:
                    raise ValueError('Contador negativo')
            fuentes[nombre] = {'sha256Fuente': sha(archivos[nombre]), 'contadores': contadores}
    faltantes = set(archivos) - fuentes.keys()
    if faltantes:
        raise ValueError('XML incompleto: faltan fuentes incluidas, no asumir cero/inexistencia: ' + str(sorted(faltantes)))
    total = {}
    for contador in ('LINE', 'BRANCH'):
        cubiertas = sum(v['contadores'].get(contador, {}).get('cubiertas', 0) for v in fuentes.values())
        no_cubiertas = sum(v['contadores'].get(contador, {}).get('noCubiertas', 0) for v in fuentes.values())
        n = cubiertas + no_cubiertas
        total[contador] = {'cubiertas': cubiertas, 'noCubiertas': no_cubiertas, 'total': n,
                          'porcentaje': 100 * cubiertas / n if n else None}
    lineas = total['LINE']
    if lineas['total'] == 0:
        raise ValueError('No hay líneas ejecutables: informe inválido, no 100%')
    # Comparación entera: 79.999 no pasa aunque su presentación se redondee a80.
    cumple = lineas['cubiertas'] * 100 >= config['minimoLineasPorCiento'] * lineas['total']
    return {'versionAlcance': config['version'], 'tipoEjecucion': tipo, 'minimoLineasPorCiento': 80,
            'cumpleLineas': cumple, 'ramasSinUmbral': True, 'totales': total,
            'sha256Manifiesto': sha(root / MANIFIESTO), 'sha256Xml': sha(xml),
            'fuentesIncluidas': dict(sorted(fuentes.items())), 'exclusiones': config['exclusiones'],
            'limites': config['limites']}


def guardar(informe, salida):
    salida.mkdir(parents=True, exist_ok=True)
    (salida / 'resultado.json').write_text(json.dumps(informe, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    filas = []
    for nombre, fuente in informe['fuentesIncluidas'].items():
        l = fuente['contadores'].get('LINE', {'cubiertas': 0, 'noCubiertas': 0})
        b = fuente['contadores'].get('BRANCH', {'cubiertas': 0, 'noCubiertas': 0})
        filas.append('<tr><td>' + html.escape(nombre) + '</td><td>' + str(l['cubiertas']) + '/' +
                     str(sum(l.values())) + '</td><td>' + str(b['cubiertas']) + '/' + str(sum(b.values())) + '</td></tr>')
    resumen = html.escape(json.dumps(informe['totales'], ensure_ascii=False, indent=2))
    exclusiones = ''.join('<li>' + html.escape(k + ': ' + v) + '</li>' for k, v in informe['exclusiones'].items())
    pagina = '<!doctype html><html lang="es"><meta charset="utf-8"><title>Cobertura lógica móvil</title>'
    pagina += '<h1>Cobertura lógica móvil — ' + html.escape(informe['tipoEjecucion']) + '</h1><pre>' + resumen + '</pre>'
    pagina += '<p>Umbral de líneas ≥80%: ' + str(informe['cumpleLineas']) + '. Ramas sin umbral.</p>'
    pagina += '<p>' + html.escape(informe['limites']) + '</p><table border="1"><tr><th>Fuente</th><th>Líneas cubiertas/total</th><th>Ramas cubiertas/total</th></tr>'
    pagina += ''.join(filas) + '</table><h2>Exclusiones explícitas</h2><ul>' + exclusiones + '</ul></html>\n'
    (salida / 'index.html').write_text(pagina, encoding='utf-8')


def verificar_registro_jacoco(path):
    registro = path.read_text(encoding='utf-8', errors='replace')
    if any(t in registro for t in ('[WARN]', '[ERROR]', 'BUILD FAILED', 'does not match', 'do not match')):
        raise ValueError('JaCoCo notificó error/IDs de clase incompatibles: no publicar cobertura')
    if 'BUILD SUCCESSFUL' not in registro or 'Analyzing ' not in registro or registro.count('Loading execution data file') < 2:
        raise ValueError('Falta ejecución combinada exitosa y diagnóstico completo de JaCoCo')
    return sha(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--xml', type=Path, required=True)
    parser.add_argument('--tipo', choices=['unitarias', 'instrumentadas', 'combinada'], required=True)
    parser.add_argument('--salida', type=Path, required=True)
    parser.add_argument('--solo-informar', action='store_true', help='Conservar informe aunque no alcance80%%; no declara aprobado.')
    parser.add_argument('--registro-jacoco', type=Path, help='Log Gradle/CLI obligatorio para combinación: rechaza IDs incompatibles.')
    args = parser.parse_args()
    if args.tipo == 'combinada' and not args.registro_jacoco:
        parser.error('La combinación exige --registro-jacoco de la misma ejecución')
    registro_sha = verificar_registro_jacoco(args.registro_jacoco) if args.registro_jacoco else None
    resultado = analizar(args.xml, args.tipo)
    if registro_sha:
        resultado['sha256RegistroJacoco'] = registro_sha
    guardar(resultado, args.salida)
    for nombre, valores in resultado['totales'].items():
        print(nombre, valores)
    print('Fuentes incluidas:', len(resultado['fuentesIncluidas']), 'Cumple líneas>=80:', resultado['cumpleLineas'])
    return 0 if resultado['cumpleLineas'] or args.solo_informar else 1


if __name__ == '__main__':
    raise SystemExit(main())
