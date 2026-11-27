"""Checks acotados de operación: sin claves reales, Docker real ni llamadas a Groq."""
import json
import os
from pathlib import Path
import socket
import subprocess
import tempfile
import unittest
from unittest.mock import Mock, patch

import iniciar_espalearn as m
from servidor_demo_lan import Servidor


class IniciadorTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.ruta = Path(self.tmp.name)
        self.demo = m.Demo(raiz=self.ruta)
        self.addCleanup(self.demo.cerrar)

    def configurar_java(self):
        self.demo.runtime.mkdir()
        self.demo.jar = self.ruta / 'artefacto.jar'
        self.demo.db = {'DB_URL': 'jdbc:mysql://127.0.0.1:3307/espalearn',
                        'DB_USER': 'fixture', 'MYSQL_PASSWORD': 'solo_fixture'}

    def test_entorno_no_hereda_activacion_claves_o_datasource(self):
        with patch.dict(os.environ, {'GROQ_ENABLED': 'true', 'GROQ_API_KEY': 'fixture',
                                      'SPRING_DATASOURCE_URL': 'otro', 'MYSQL_PASSWORD': 'otro',
                                      'JAVA_TOOL_OPTIONS': 'otro'}):
            e = m.entorno_limpio()
        self.assertFalse(any(k.startswith(('GROQ_', 'SPRING_', 'MYSQL_')) for k in e))
        self.assertNotIn('JAVA_TOOL_OPTIONS', e)
        self.assertIn('PATH', e)

    def test_no_inventa_credenciales_para_volumen_existente(self):
        with patch.object(m.subprocess, 'run', return_value=Mock(returncode=0)):
            with self.assertRaises(m.ErrorDemo):
                self.demo.preparar_mysql()
        self.assertFalse(self.demo.archivo_env.exists())

    def test_env_nueva_aleatoria_y_mysql_sano_no_se_recrea(self):
        config = {'services': {'mysql': {'environment': {'MYSQL_PASSWORD': 'fixture',
                   'MYSQL_ROOT_PASSWORD': 'otra_fixture', 'MYSQL_USER': 'espalearn'},
                   'ports': [{'published': '3307'}]}}}
        with patch.object(m.subprocess, 'run', return_value=Mock(returncode=1)), \
             patch.object(m, 'capturar', side_effect=[json.dumps(config), 'contenedor_fixture', 'healthy']) as c:
            self.demo.preparar_mysql()
        self.assertTrue(self.demo.archivo_env.exists())
        self.assertNotIn('REEMPLAZAR', self.demo.archivo_env.read_text())
        self.assertEqual(c.call_count, 3)  # No compose up para el MySQL ya sano.
        self.assertTrue(self.demo.db['DB_URL'].endswith('/espalearn?connectionTimeZone=UTC'))

    def test_modo_off_omite_clave_y_no_la_pone_en_argumentos(self):
        self.configurar_java()
        with patch.object(m, 'puerto_libre'), patch.object(m, 'esperar'), \
             patch.object(m.subprocess, 'Popen') as p:
            self.demo.iniciar_java(ia=False, clave='fixture_nunca_usar')
        args, kwargs = p.call_args
        self.assertEqual(kwargs['env']['GROQ_ENABLED'], 'false')
        self.assertEqual(kwargs['env']['GROQ_API_KEY'], '')
        self.assertNotIn('MYSQL_ROOT_PASSWORD', kwargs['env'])
        self.assertNotIn('fixture_nunca_usar', str(args))
        self.demo.java = None

    def test_modo_on_solo_entorno_y_limites_sin_reset(self):
        self.configurar_java()
        with patch.object(m, 'puerto_libre'), patch.object(m, 'esperar'), \
             patch.object(m.subprocess, 'Popen') as p:
            self.demo.iniciar_java(ia=True, clave='fixture_no_real', intentos=3)
        args, kwargs = p.call_args
        self.assertEqual(kwargs['env']['GROQ_API_KEY'], 'fixture_no_real')
        self.assertEqual(kwargs['env']['GROQ_ENABLED'], 'true')
        self.assertEqual(kwargs['env']['GROQ_DAILY_REQUESTS'], '3')
        self.assertEqual(kwargs['env']['GROQ_DAILY_TOKENS'], '4096')
        self.assertNotIn('fixture_no_real', str(args))
        self.demo.java = None

    def test_modo_on_sin_clave_no_lanza_java(self):
        with patch.object(m.subprocess, 'Popen') as p, self.assertRaises(m.ErrorDemo):
            self.demo.iniciar_java(ia=True)
        p.assert_not_called()

    def test_limite_invalido_no_lanza_java(self):
        with patch.object(m.subprocess, 'Popen') as p, self.assertRaises(m.ErrorDemo):
            self.demo.iniciar_java(ia=True, clave='fixture', intentos=13)
        p.assert_not_called()

    def test_cierre_solo_controla_sus_dos_hijos(self):
        self.demo.java, self.demo.proxy = Mock(), Mock()
        a, b = self.demo.java, self.demo.proxy
        a.poll.return_value = b.poll.return_value = None
        self.demo.cerrar()
        a.terminate.assert_called_once()
        b.terminate.assert_called_once()
        a.poll.return_value = b.poll.return_value = 0

    def test_puerto_ocupado_no_se_adopta_ni_se_mata(self):
        with socket.socket() as s:
            s.bind(('127.0.0.1', 0))
            s.listen()
            with self.assertRaises(m.ErrorDemo):
                m.puerto_libre('127.0.0.1', s.getsockname()[1])

    def test_perfil_test_no_se_activa_en_instalacion_normal(self):
        self.assertNotIn('--profile', self.demo.compose('config'))
        prueba = m.Demo(raiz=self.ruta, servicio='mysql-test')
        cmd = prueba.compose('config')
        self.assertEqual(cmd[cmd.index('--profile') + 1], 'test')

    def test_proxy_admite_lista_explicita_no_toda_red(self):
        s = Servidor('127.0.0.1', ['10.20.30.2', '10.20.30.3'], puerto=0, backend=18080)
        self.addCleanup(s.server_close)
        self.assertEqual(s.permitidas, {'127.0.0.1', '10.20.30.2', '10.20.30.3'})
        self.assertNotIn('10.20.30.4', s.permitidas)
        self.assertEqual(s.backend, 18080)


if __name__ == '__main__':
    unittest.main()
