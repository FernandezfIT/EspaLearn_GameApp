"""Pruebas del cálculo/guard: estos XML son fixtures, nunca evidencia de cobertura Android."""
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import xml.etree.ElementTree as ET
import informar_cobertura as modulo


class InformeCoberturaTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.base = self.root/'main'
        self.base.mkdir()
        for nombre in ['A.kt', 'B.kt', 'Ui.kt']:
            (self.base/nombre).write_text('// fixture\n', encoding='utf-8')
        self.config = {'version': 1, 'raizFuentes': 'main', 'minimoLineasPorCiento': 80,
                       'exclusiones': {'Ui.kt': 'Sólo presentación fixture'}, 'limites': 'Fixture, no ejecución real'}
        self.configurar()
        self.xml = self.root/'report.xml'

    def configurar(self):
        p = self.root/modulo.MANIFIESTO
        p.parent.mkdir(exist_ok=True)
        p.write_text(json.dumps(self.config), encoding='utf-8')

    def documento(self, a=(80, 20), b=(0, 100), con_b=True):
        documento = ET.Element('report')
        paquete = ET.SubElement(documento, 'package', name='com/example/espalearn')
        for nombre, (cubiertas, perdidas) in [('A.kt', a), ('B.kt', b), ('Ui.kt', (9999, 0))]:
            if nombre == 'B.kt' and not con_b:
                continue
            f = ET.SubElement(paquete, 'sourcefile', name=nombre)
            ET.SubElement(f, 'counter', type='LINE', covered=str(cubiertas), missed=str(perdidas))
        ET.ElementTree(documento).write(self.xml, encoding='utf-8')

    def test_incluye_fuente_no_ejercitada_y_no_promedia_porcentajes(self):
        self.documento()
        r = modulo.analizar(self.xml, 'unitarias', self.root)
        self.assertEqual(200, r['totales']['LINE']['total'])
        self.assertEqual(40, r['totales']['LINE']['porcentaje'])
        self.assertFalse(r['cumpleLineas'])
        self.assertEqual(['A.kt', 'B.kt'], list(r['fuentesIncluidas']))

    def test_80_exacto_pasa_y_ramas_ausentes_no_se_inventan(self):
        self.documento(b=(80, 20))
        r = modulo.analizar(self.xml, 'combinada', self.root)
        self.assertTrue(r['cumpleLineas'])
        self.assertIsNone(r['totales']['BRANCH']['porcentaje'])
        self.assertTrue(r['ramasSinUmbral'])

    def test_redondear_79_999_no_permite_aprobar(self):
        self.documento(a=(79999, 20001), b=(0, 0))
        self.assertFalse(modulo.analizar(self.xml, 'unitarias', self.root)['cumpleLineas'])

    def test_fuente_incluida_ausente_del_xml_bloquea(self):
        self.documento(con_b=False)
        with self.assertRaisesRegex(ValueError, 'faltan fuentes'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_fuente_nueva_se_incluye_por_defecto_no_se_oculta(self):
        self.documento()
        (self.base/'Nueva.kt').write_text('// nueva\n', encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'Nueva.kt'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_exclusion_sin_archivo_no_se_admite(self):
        self.documento()
        self.config['exclusiones']['Inexistente.kt'] = 'motivo'
        self.configurar()
        with self.assertRaisesRegex(ValueError, 'Exclusiones sin fuente'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_no_se_puede_bajar_umbral_silenciosamente(self):
        self.config['minimoLineasPorCiento'] = 60
        self.configurar()
        with self.assertRaisesRegex(ValueError, 'Criterio v1'):
            modulo.alcance(self.root)

    def test_cero_lineas_no_equivale_a_100(self):
        self.documento(a=(0, 0), b=(0, 0))
        with self.assertRaisesRegex(ValueError, 'No hay líneas'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_contadores_negativos_bloquean(self):
        self.documento(a=(-1, 50))
        with self.assertRaisesRegex(ValueError, 'negativo'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_fuentes_duplicadas_no_inflan_resultado(self):
        self.documento()
        doc = ET.parse(self.xml)
        ET.SubElement(doc.getroot().find('package'), 'sourcefile', name='A.kt')
        doc.write(self.xml)
        with self.assertRaisesRegex(ValueError, 'duplicada'):
            modulo.analizar(self.xml, 'unitarias', self.root)

    def test_guardar_html_json_mantiene_estado_reprobado(self):
        self.documento()
        salida = self.root/'salida'
        modulo.guardar(modulo.analizar(self.xml, 'unitarias', self.root), salida)
        self.assertFalse(json.loads((salida/'resultado.json').read_text())['cumpleLineas'])
        self.assertIn('False', (salida/'index.html').read_text(encoding='utf-8'))

    def test_ids_incompatibles_impiden_publicar_combinacion(self):
        registro = self.root/'jacoco.log'
        registro.write_text('[WARN] Classes do not match execution data.\nBUILD SUCCESSFUL', encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'incompatibles'):
            modulo.verificar_registro_jacoco(registro)

    def test_log_sin_ejecucion_no_valida_combinacion(self):
        registro = self.root/'jacoco.log'
        registro.write_text('BUILD SUCCESSFUL\n', encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'diagnóstico completo'):
            modulo.verificar_registro_jacoco(registro)

    def test_log_completo_valido_tiene_huella(self):
        registro = self.root/'jacoco.log'
        registro.write_text('Loading execution data file A\nLoading execution data file B\nAnalyzing 3 classes.\nBUILD SUCCESSFUL\n', encoding='utf-8')
        self.assertEqual(modulo.sha(registro), modulo.verificar_registro_jacoco(registro))

    def test_ayuda_cli_tambien_funciona_con_python314(self):
        with patch('sys.argv', ['informar_cobertura.py', '--help']):
            with self.assertRaises(SystemExit) as e:
                modulo.main()
            self.assertEqual(0, e.exception.code)


if __name__ == '__main__':
    unittest.main()
