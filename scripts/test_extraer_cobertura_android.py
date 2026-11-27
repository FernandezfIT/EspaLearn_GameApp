"""Fixtures de transporte: ningún ADB/dispositivo real en estas pruebas."""
import io
import tarfile
from types import SimpleNamespace
import unittest
from unittest.mock import patch
from extraer_cobertura_android import extraer


class ExtraerCoberturaTest(unittest.TestCase):
    def paquete(self, datos, nombre='files/cobertura.ec'):
        archivo = io.BytesIO()
        with tarfile.open(fileobj=archivo, mode='w') as tar:
            miembro = tarfile.TarInfo(nombre)
            miembro.size = len(datos)
            tar.addfile(miembro, io.BytesIO(datos))
        return archivo.getvalue()

    def test_solo_binario_de_miembro_tar_sin_estadisticas_stderr(self):
        datos = bytes.fromhex('01c0c0') + b'x' * 100
        with patch('extraer_cobertura_android.subprocess.run', side_effect=[
            SimpleNamespace(stdout='EspaLearn_F4_Verificacion\nOK\n'),
            SimpleNamespace(stdout=self.paquete(datos) + b'fake remote stderr\n')
        ]) as ejecutar:
            self.assertEqual(datos, extraer('adb-fixture'))
            self.assertTrue(all('emulator-5556' in c.args[0] for c in ejecutar.call_args_list))

    def test_avd_no_dedicado_se_rechaza_antes_de_extraer(self):
        with patch('extraer_cobertura_android.subprocess.run', return_value=SimpleNamespace(stdout='Pixel_6a\nOK\n')) as ejecutar:
            with self.assertRaisesRegex(ValueError, 'AVD dedicado'):
                extraer('adb-fixture')
            self.assertEqual(1, ejecutar.call_count)

    def test_datos_invalidos_no_se_guardan(self):
        with patch('extraer_cobertura_android.subprocess.run', side_effect=[
            SimpleNamespace(stdout='EspaLearn_F4_Verificacion\nOK\n'),
            SimpleNamespace(stdout=self.paquete(b'not jacoco' * 20))
        ]):
            with self.assertRaisesRegex(ValueError, 'inválida'):
                extraer('adb-fixture')

    def test_no_acepta_otro_archivo_del_tar(self):
        with patch('extraer_cobertura_android.subprocess.run', side_effect=[
            SimpleNamespace(stdout='EspaLearn_F4_Verificacion\nOK\n'),
            SimpleNamespace(stdout=self.paquete(b'x' * 150, 'files/otro.ec'))
        ]):
            with self.assertRaises(KeyError):
                extraer('adb-fixture')


if __name__ == '__main__':
    unittest.main()
