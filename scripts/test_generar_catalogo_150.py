"""V11 completa y aditiva, fuente congelada y protección contra reescritura."""
import copy
from pathlib import Path
import tempfile
import unittest
from generar_catalogo_150 import DESTINO,VERSION,cargar_publicacion,generar,guardar_nueva
from validar_catalogo import ROOT,cargar

class Generar150Test(unittest.TestCase):
    def setUp(self):
        self.doc,self.arte=cargar_publicacion()

    def test_sql_congelado_coincide_y_es_aditivo(self):
        sql=generar(self.doc,self.arte)
        self.assertEqual((ROOT/DESTINO).read_text(encoding='utf-8'),sql)
        self.assertEqual(150,sql.count(VERSION.encode().hex()))
        self.assertEqual(1,sql.count('INSERT INTO palabras'))
        for op in ('UPDATE ','DELETE ','TRUNCATE ','IGNORE '):self.assertNotIn(op,sql)

    def test_sesenta_no_se_publican_bajo_nombre150(self):
        self.doc['palabras']=self.doc['palabras'][:60]
        with self.assertRaisesRegex(ValueError,'150'):generar(self.doc,self.arte)

    def test_ultima_ficha_pendiente_sigue_bloqueada(self):
        self.doc['palabras'][-1]['revisionLexica']='pendiente'
        with self.assertRaisesRegex(ValueError,'revisión'):generar(self.doc,self.arte)

    def test_no_sobrescribe_migracion_distinta(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/'V11.sql';p.write_text('anterior',encoding='utf-8')
            with self.assertRaisesRegex(ValueError,'no se sobrescribe'):guardar_nueva(p,'nuevo')
            self.assertEqual('anterior',p.read_text())

    def test_repetir_generacion_identica_no_reescribe(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/'V11.sql';self.assertTrue(guardar_nueva(p,'igual'))
            before=p.stat().st_mtime_ns
            self.assertFalse(guardar_nueva(p,'igual'));self.assertEqual(before,p.stat().st_mtime_ns)

    def test_publicacion_congelada_no_depende_de_estado_vivo(self):
        actual,_=cargar();self.assertEqual(self.doc['palabras'],actual['palabras'])
        cambiado=copy.deepcopy(self.doc);cambiado['estado']='otro_estado'
        self.assertNotEqual(cambiado['estado'],cargar_publicacion()[0]['estado'])
        self.assertEqual((ROOT/DESTINO).read_text(encoding='utf-8'),generar(*cargar_publicacion()))

if __name__=='__main__':unittest.main()
