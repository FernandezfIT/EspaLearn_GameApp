"""Regresiones del control editorial; no prueban semántica mediante mocks."""
import copy
import json
import tempfile
import unicodedata
from pathlib import Path
import shutil
import unittest
from validar_catalogo import ROOT, cargar, validar


class CatalogoTest(unittest.TestCase):
    def setUp(self):
        self.doc, self.arte = copy.deepcopy(cargar())

    def errores(self):
        return validar(self.doc, self.arte)

    def test_inventario_completo_pasa_control_editorial(self):
        self.assertEqual(150, len(self.doc['palabras']))
        self.assertEqual(150, len(self.arte['imagenes']))
        activacion = json.loads((ROOT/'contenido/inventario-v1.json').read_text(encoding='utf-8'))['activacion']
        self.assertEqual('catalogo-150-v1', activacion['versionCatalogo'])
        self.assertEqual('V11', activacion['schema'])
        self.assertEqual([], self.errores())

    def test_ciento_cincuenta_pasan_guard_estructural_no_certificacion_pedagogica(self):
        self.assertEqual([], validar(self.doc, self.arte, publicable=True))
        self.assertFalse(self.doc['validacionPedagogica'])

    def test_noventa_no_se_publican_como_catalogo_de_150(self):
        self.doc['palabras'] = self.doc['palabras'][:90]
        errors = validar(self.doc, self.arte, publicable=True)
        self.assertTrue(any('150' in e for e in errors))
        self.assertFalse(any('lotes' in e for e in errors))

    def test_sesenta_no_se_publican_como_catalogo_de_150(self):
        self.doc['palabras'] = self.doc['palabras'][:60]
        errors = validar(self.doc, self.arte, publicable=True)
        self.assertTrue(any('150' in e for e in errors))
        self.assertFalse(any('lotes' in e for e in errors))

    def test_treinta_no_se_publican_como_catalogo_de_150(self):
        self.doc['palabras'] = self.doc['palabras'][:30]
        errors = validar(self.doc, self.arte, publicable=True)
        self.assertTrue(any('150' in e for e in errors))
        self.assertFalse(any('lotes' in e for e in errors))

    def test_diez_ademas_no_forman_lotes_completos_de_tres(self):
        self.doc['palabras'] = self.doc['palabras'][:10]
        errors = validar(self.doc, self.arte, publicable=True)
        self.assertTrue(any('150' in e for e in errors))
        self.assertTrue(any('lotes' in e for e in errors))

    def test_agregar_no_reescribe_ni_reordena_el_piloto(self):
        original = json.loads((ROOT/'contenido/catalogo-piloto-v1.json').read_text(encoding='utf-8'))
        self.assertEqual(original['palabras'], self.doc['palabras'][:10])
        self.assertFalse(self.doc['validacionPedagogica'])

    def test_conserva_unicode_turco_y_no_incorpora_gallina_ambigua(self):
        palabras = {p['palabraId']: p for p in self.doc['palabras']}
        self.assertEqual('İnek', palabras['vaca']['apoyoTurco'])
        self.assertEqual('Dişi koyun', palabras['oveja']['apoyoTurco'])
        self.assertEqual('Balık', palabras['pez']['apoyoTurco'])
        self.assertNotIn('gallina', palabras)

    def test_agregar_no_reescribe_ni_reordena_lote02(self):
        original = json.loads((ROOT/'contenido/lote-02-v1.json').read_text(encoding='utf-8'))
        self.assertEqual(original['palabras'], self.doc['palabras'][10:30])

    def test_lote03_conserva_decisiones_de_revision(self):
        palabras = {p['palabraId']: p for p in self.doc['palabras']}
        self.assertEqual('Kurşun kalem', palabras['lapiz']['apoyoTurco'])
        self.assertEqual('Zarf', palabras['sobre']['apoyoTurco'])
        self.assertEqual('Elbise', palabras['vestido']['apoyoTurco'])
        self.assertTrue({'bufanda', 'sobre', 'vestido'}.issubset(palabras))
        self.assertTrue({'mochila', 'cuaderno', 'camiseta'}.isdisjoint(palabras))
        codigos = {a['imagenClave']: a['codigo'] for a in self.arte['imagenes']}
        self.assertEqual('2709', codigos['openmoji_sobre'])
        self.assertEqual('1F457', codigos['openmoji_vestido'])

    def test_agregar_no_reescribe_ni_reordena_lote03(self):
        original = json.loads((ROOT/'contenido/lote-03-v1.json').read_text(encoding='utf-8'))
        self.assertEqual(original['palabras'], self.doc['palabras'][30:60])

    def test_lote04_conserva_sentidos_y_apoyos_adicionales(self):
        palabras = {p['palabraId']: p for p in self.doc['palabras']}
        self.assertEqual('Gökkuşağı', palabras['arcoiris']['apoyoTurco'])
        self.assertEqual('Kaplumbağa', palabras['tortuga']['apoyoTurco'])
        self.assertEqual('La figura de estrella tiene puntas.', palabras['estrella']['explicacion'])
        self.assertTrue(any('tua.gov.tr' in u for u in palabras['cohete']['fuentes']))
        self.assertIn('cilindrada', palabras['moto']['observacionLexica'])

    def test_atribucion_acepta_unicode_canonicamente_equivalente(self):
        tren = next(a for a in self.arte['imagenes'] if a['imagenClave'] == 'openmoji_tren')
        tren['autor'] = unicodedata.normalize('NFD', 'Nadja Grün')
        self.assertEqual([], self.errores())

    def test_atribucion_no_elimina_diacriticos_del_nombre(self):
        tren = next(a for a in self.arte['imagenes'] if a['imagenClave'] == 'openmoji_tren')
        tren['autor'] = 'Nadja Grun'
        self.assertTrue(any('atribución de autor' in e for e in self.errores()))

    def test_agregar_no_reescribe_ni_reordena_lote04(self):
        original = json.loads((ROOT/'contenido/lote-04-v1.json').read_text(encoding='utf-8'))
        self.assertEqual(original['palabras'], self.doc['palabras'][60:90])

    def test_lote05_conserva_frases_corregidas_y_compuestos_verificados(self):
        palabras = {p['palabraId']: p for p in self.doc['palabras']}
        self.assertEqual('El arroz se usa como alimento.', palabras['arroz']['explicacion'])
        self.assertEqual('El pulpo es un molusco.', palabras['pulpo']['explicacion'])
        self.assertEqual('El huevo de ave tiene cáscara.', palabras['huevo']['explicacion'])
        self.assertEqual('Ampolleta', palabras['ampolleta']['textoEspanol'])
        self.assertEqual('Fotoğraf makinesi', palabras['camara']['apoyoTurco'])
        self.assertEqual('Asma kilit', palabras['candado']['apoyoTurco'])
        self.assertEqual('yıldırım', palabras['rayo']['apoyoTurco'])

    def test_ficha_final_sin_revision_no_pasa_publicable(self):
        self.doc['palabras'][-1]['revisionVisual'] = 'pendiente'
        self.assertTrue(any('revisión' in e for e in validar(self.doc, self.arte, publicable=True)))

    def test_id_duplicado(self):
        self.doc['palabras'][1]['palabraId'] = 'pan'
        self.assertTrue(any('ID inválido o duplicado' in e for e in self.errores()))

    def test_campo_ausente(self):
        del self.doc['palabras'][0]['apoyoTurco']
        self.assertTrue(any('campos obligatorios' in e for e in self.errores()))

    def test_respuesta_no_puede_apuntar_al_distractor(self):
        self.doc['palabras'][0]['respuestaEsperadaId'] = 'pan_b'
        self.assertTrue(any('respuesta esperada' in e for e in self.errores()))

    def test_id_de_respuesta_debe_existir(self):
        self.doc['palabras'][0]['respuestaEsperadaId'] = 'ajena'
        self.assertTrue(any('respuesta esperada' in e for e in self.errores()))

    def test_opciones_no_pueden_ser_identicas(self):
        self.doc['palabras'][0]['opciones'][1]['textoEspanol'] = 'Pan'
        self.assertTrue(any('opciones duplicadas' in e for e in self.errores()))

    def test_imagen_ajena_no_se_acepta(self):
        self.doc['palabras'][0]['imagenClave'] = 'otra'
        self.assertTrue(any('imagen no registrada' in e for e in self.errores()))

    def test_fuente_insegura_no_sustituye_evidencia(self):
        self.doc['palabras'][0]['fuentes'] = ['http://dle.rae.es/pan']
        self.assertTrue(any('evidencia' in e for e in self.errores()))

    def test_sin_revision_visual_no_pasa(self):
        self.doc['palabras'][0]['revisionVisual'] = 'pendiente'
        self.assertTrue(any('revisión' in e for e in self.errores()))

    def test_no_normaliza_silenciosamente_el_texto(self):
        self.doc['palabras'][4]['textoEspanol'] = 'Limo\u0301n'
        self.assertTrue(any('NFC' in e for e in self.errores()))

    def test_texto_con_salto_de_linea(self):
        self.doc['palabras'][0]['explicacion'] += '\nOtra línea'
        self.assertTrue(any('una línea' in e for e in self.errores()))

    def test_hash_cambiado(self):
        self.arte['imagenes'][0]['sha256'] = '0' * 64
        self.assertTrue(any('SHA-256' in e for e in self.errores()))

    def test_autor_conocido_no_sustituye_codigo_en_creditos(self):
        self.arte['imagenes'][0]['codigo'] = 'FFFFF'
        self.assertTrue(any('código gráfico en créditos' in e for e in self.errores()))

    def test_fuente_de_arte_no_puede_ser_master(self):
        self.arte['imagenes'][0]['urlOriginal'] = 'https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/color/618x618/1F35E.png'
        self.assertTrue(any('procedencia' in e for e in self.errores()))

    def test_no_lee_rutas_fuera_del_proyecto(self):
        self.arte['imagenes'][0]['archivo'] = '../privado.png'
        self.assertTrue(any('fuera del proyecto' in e for e in self.errores()))

    def test_no_omite_arte_sin_mapping_android(self):
        self.arte['imagenes'][0]['imagenClave'] = 'clave_inventada'
        self.assertTrue(any('mapping Android' in e for e in self.errores()))

    def test_falta_de_licencia_o_creditos_bloquea(self):
        with tempfile.TemporaryDirectory() as td:
            self.assertTrue(any('licencia' in e for e in validar(self.doc, self.arte, td)))

    def test_png_alterado_es_detectado(self):
        with tempfile.TemporaryDirectory() as td:
            root = Path(td)
            for arte in self.arte['imagenes']:
                f = root/arte['archivo']; f.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(ROOT/arte['archivo'], f)
            file = root/self.arte['imagenes'][0]['archivo']
            file.write_bytes(b'archivo que no es PNG')
            errores = validar(self.doc, self.arte, root)
            self.assertTrue(any('PNG original' in e for e in errores))
            self.assertTrue(any('SHA-256' in e for e in errores))

    def test_referencia_de_verificacion_debe_existir(self):
        self.doc['verificacion'] = 'contenido/no-existe.md'
        self.assertTrue(any('verificación independiente' in e for e in self.errores()))

    def test_licencia_sin_url_no_produce_excepcion(self):
        self.arte['urlLicencia'] = None
        self.assertTrue(any('URL de licencia' in e for e in self.errores()))

    def test_estructura_invalida_no_se_interpreta_como_catalogo(self):
        self.assertTrue(validar([], self.arte))
        self.doc['palabras'] = []
        self.assertTrue(self.errores())


class LecturaInventarioTest(unittest.TestCase):
    def setUp(self):
        self.temporal = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporal.cleanup)
        self.root = Path(self.temporal.name)/'proyecto'
        shutil.copytree(ROOT/'contenido', self.root/'contenido')
        self.path = self.root/'contenido/inventario-v1.json'
        self.inventario = json.loads(self.path.read_text(encoding='utf-8'))

    def guardar(self):
        self.path.write_text(json.dumps(self.inventario), encoding='utf-8')

    def test_no_descubre_lotes_ajenos_por_glob(self):
        (self.root/'contenido/no-declarado.json').write_text('no es JSON', encoding='utf-8')
        doc, _ = cargar(self.root)
        self.assertEqual(150, len(doc['palabras']))

    def test_bloquea_referencia_repetida(self):
        self.inventario['lotes'].append(self.inventario['lotes'][0])
        self.guardar()
        with self.assertRaisesRegex(ValueError, 'repetida'):
            cargar(self.root)

    def test_no_lee_referencias_fuera_del_proyecto(self):
        (self.root.parent/'externo.json').write_text('no debe leerse', encoding='utf-8')
        self.inventario['lotes'][1]['catalogo'] = '../externo.json'
        self.guardar()
        with self.assertRaisesRegex(ValueError, 'fuera del proyecto'):
            cargar(self.root)

    def test_bloquea_ruta_absoluta_aunque_este_dentro_del_proyecto(self):
        self.inventario['lotes'][0]['catalogo'] = str((self.root/'contenido/catalogo-piloto-v1.json').resolve())
        self.guardar()
        with self.assertRaisesRegex(ValueError, 'relativa inválida'):
            cargar(self.root)

    def test_verificacion_se_exige_por_lote_no_solo_en_indice(self):
        (self.root/'contenido/VERIFICACION-LOTE-02.md').unlink()
        with self.assertRaisesRegex(ValueError, 'referencia editorial existente'):
            cargar(self.root)

    def test_no_combina_commits_distintos(self):
        path = self.root/'contenido/openmoji-lote02-manifest.json'
        arte = json.loads(path.read_text(encoding='utf-8'))
        arte['commit'] = 'a'*40
        path.write_text(json.dumps(arte), encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'compartir'):
            cargar(self.root)

    def test_no_admite_validacion_pedagogica_global_inventada(self):
        self.inventario['validacionPedagogica'] = True
        self.guardar()
        with self.assertRaisesRegex(ValueError, 'global no coincide'):
            cargar(self.root)

    def test_no_deduplica_silenciosamente_ids_de_lotes_distintos(self):
        path = self.root/'contenido/lote-02-v1.json'
        doc = json.loads(path.read_text(encoding='utf-8'))
        doc['palabras'][0]['palabraId'] = 'pan'
        path.write_text(json.dumps(doc), encoding='utf-8')
        palabras, arte = cargar(self.root)
        self.assertEqual(150, len(palabras['palabras']))
        self.assertTrue(any('ID inválido o duplicado' in e for e in validar(palabras, arte, self.root)))

    def test_rechaza_objeto_no_lista_en_lotes(self):
        self.inventario['lotes'] = {}
        self.guardar()
        with self.assertRaisesRegex(ValueError, 'lista no vacía'):
            cargar(self.root)

    def test_rechaza_json_raiz_que_no_es_objeto(self):
        self.path.write_text('[]', encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'objeto JSON'):
            cargar(self.root)

    def test_rechaza_lista_vacia_en_modulo(self):
        path = self.root/'contenido/lote-02-v1.json'
        doc = json.loads(path.read_text(encoding='utf-8'))
        doc['palabras'] = []
        path.write_text(json.dumps(doc), encoding='utf-8')
        with self.assertRaisesRegex(ValueError, 'listas no vacías'):
            cargar(self.root)


if __name__ == '__main__':
    unittest.main()
