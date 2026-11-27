"""La activación parcial es opt-in y aditiva, no publicación de 150."""
import copy
import json
from pathlib import Path
import shutil
import tempfile
import unittest
from generar_catalogo_demo import DESTINO, VERSION, cargar_publicacion, generar
from validar_catalogo import ROOT, cargar


class GenerarDemoTest(unittest.TestCase):
    def setUp(self):
        self.doc, self.arte = cargar_publicacion()

    def test_sql_retenido_coincide_y_no_modifica_historia(self):
        sql = generar(self.doc, self.arte, provisional=True)
        self.assertEqual((ROOT/DESTINO).read_text(encoding='utf-8'), sql)
        self.assertNotIn('UPDATE ', sql)
        self.assertNotIn('DELETE ', sql)
        self.assertNotIn('TRUNCATE ', sql)
        self.assertEqual(1, sql.count('INSERT INTO palabras'))
        self.assertEqual(60, sql.count(VERSION.encode().hex()))
        self.assertIn('db/demo/', DESTINO.as_posix())

    def test_estado_actual_no_cambia_sql_historico(self):
        actual, _ = cargar()
        self.assertEqual(self.doc['palabras'], actual['palabras'][:len(self.doc['palabras'])])
        with tempfile.TemporaryDirectory() as td:
            root = Path(td)
            shutil.copytree(ROOT/'contenido/publicaciones', root/'contenido/publicaciones')
            (root/'contenido/inventario-v1.json').write_text(json.dumps(
                {'estado':'editorial_futuro','lotes':[]}), encoding='utf-8')
            self.assertEqual((ROOT/DESTINO).read_text(encoding='utf-8'),
                             generar(*cargar_publicacion(root), provisional=True))

    def test_no_se_habilita_sin_opt_in_provisional(self):
        with self.assertRaisesRegex(ValueError, '150'):
            generar(self.doc, self.arte)

    def test_version_no_admite_cantidad_distinta(self):
        doc = copy.deepcopy(self.doc)
        doc['palabras'] = doc['palabras'][:30]
        with self.assertRaisesRegex(ValueError, 'exactamente 60'):
            generar(doc, self.arte, provisional=True)

    def test_ficha_sin_revision_sigue_bloqueada(self):
        self.doc['palabras'][0]['revisionLexica'] = 'pendiente'
        with self.assertRaisesRegex(ValueError, 'revisión'):
            generar(self.doc, self.arte, provisional=True)


if __name__ == '__main__':
    unittest.main()
