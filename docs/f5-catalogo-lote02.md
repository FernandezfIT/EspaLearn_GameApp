# F5 — inventario editorial ampliado a 30 de 150

**Informe histórico de este corte.** El inventario se amplió después a [60 de 150](f5-catalogo-lote03.md). Los resultados y la disponibilidad ADB indicados abajo corresponden al lote 02; el validador actual agrega todos los lotes declarados, no sólo treinta.

26/11/2026. Tras «OK, sigamos avanzando», se añaden veinte fichas al piloto de diez. **No se activa este inventario en MySQL, no se actualiza la demo ni se declara F5 completo.** La autorización para continuar no se interpreta como confirmación de pruebas manuales del mapa.

## Entrega

- [Índice explícito del inventario](../contenido/inventario-v1.json), versión editorial `editorial-30-v1`: conserva el [piloto original](../contenido/catalogo-piloto-v1.json) y agrega [lote 02](../contenido/lote-02-v1.json), sin reescribir los primeros diez registros.
- [Referencia acumulada de verificación](../contenido/VERIFICACION-INVENTARIO.md) y [cotejo independiente del lote 02](../contenido/VERIFICACION-LOTE-02.md), con remisiones, fuentes abiertas y límites. Verificación asistida por IA, no traducción certificada, revisión nativa ni validación pedagógica.
- Veinte PNG originales nuevos OpenMoji 17.0.0, mismo commit inmutable que el piloto. [Manifiesto del lote 02](../contenido/openmoji-lote02-manifest.json) con autores, URL original y SHA-256. Nuevos PNG: 241.557 bytes; total de treinta: 330.815 bytes.
- Registro Android explícito para treinta recursos `openmoji_*`, descripciones locales y créditos actualizados. Conserva claves y dibujos Canvas anteriores. Licencia completa consultable sin servidor.
- Validador agrega únicamente los lotes declarados. Rechaza referencias repetidas, fuera del proyecto, metadatos gráficos incompatibles, referencias de verificación ausentes y validación pedagógica global inconsistente. No oculta duplicados por deduplicación ni descubre archivos arbitrarios por glob.

**Lotes editoriales no significa tríos fijos del juego.** Se mantiene el sorteo del servidor al comenzar cada recorrido; sus tres palabras permanecen durante las tres etapas. No se asignan palabras a nodos futuros desde estos JSON.

### Veinte fichas nuevas

| Español | Apoyo turco | OpenMoji |
|---|---|---|
| Uva | Üzüm | 1F347 |
| Sandía | Karpuz | 1F349 |
| Fresa | Çilek | 1F353 |
| Cereza | Kiraz | 1F352 |
| Piña | Ananas | 1F34D |
| Kiwi, fruta | Kivi | 1F95D |
| Durazno | Şeftali | 1F351 |
| Palta | Avokado | 1F951 |
| Pepino | Salatalık | 1F952 |
| Brócoli | Brokoli | 1F966 |
| Perro | Köpek | 1F415 |
| Gato | Kedi | 1F408 |
| Conejo | Tavşan | 1F407 |
| Ratón | Fare | 1F401 |
| Vaca | İnek | 1F404 |
| Caballo | At | 1F40E |
| Oveja, sentido femenino | Dişi koyun | 1F411 |
| Cerdo | Domuz | 1F416 |
| Pez, animal vivo | Balık | 1F41F |
| Pato | Ördek | 1F986 |

Gallina se descartó porque 1F414/chicken no asegura el sentido femenino. Pez fue verificado por separado. El apoyo de oveja explicita hembra; no se afirma que koyun sea exclusivamente femenino. Conejo conserva la equivalencia corroborada, sin trasladar una clasificación obsoleta como roedor. Las discrepancias de fuentes y los sentidos de fruta frente a planta/ave constan en la referencia retenida.

### Láminas inspeccionadas

Composición documental con rótulos, no pantallas de la app. Los PNG usados en práctica no contienen esos rótulos.

![Diez alimentos del lote 02](evidencia/catalogo-lote02-alimentos.png)

![Diez animales del lote 02](evidencia/catalogo-lote02-animales.png)

Arte OpenMoji, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/): Hend Hourani, Marius Schnabel, Liz Bravo, Sofie Ascherl y Selina Bauder para este lote; atribución por recurso y procedencia en su manifiesto. [Proyecto original](https://openmoji.org/). Composición de láminas para documentación; los recursos de la app mantienen los originales sin edición artística. La licencia gráfica no se atribuye al código propio.

La inspección visual fue técnica por el agente principal; no se atribuye a Felipe, a niños o a revisores humanos. No acredita reconocimiento pedagógico de las siluetas.

## Verificación ejecutada

```bash
python scripts/validar_catalogo.py
python -m unittest discover -s scripts -p 'test_*.py' -v
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- **35 pruebas Python** aprobadas. Incluyen regresiones previas, conservación de orden/datos del piloto, Unicode turco, exclusión de gallina, agregación explícita, rutas y consistencia entre lotes.
- **190 unitarias Android**, 0 fallos/errores/omitidas; XML inspeccionados. No son 190 pruebas nuevas ni una medición de cobertura.
- Build debug y APK de instrumentación correctas. Lint: **0 errores, 24 advertencias**, XML inspeccionado; sin actualizar dependencias.
- **19 instrumentadas** aprobadas: decodificación/presentación de los treinta PNG y consulta de atribución/licencia, además de regresión de mapa, perfil/contenedor, recorridos, repaso, descarte y reanudación. Misma cantidad de casos que antes; se amplió el recorrido de imágenes dentro del caso existente.
- Aislamiento: `emulator-5556`/AVD de pruebas, Spring `8082`, MySQL temporal y Groq deshabilitado. No se escribió al otro dispositivo ADB ni a la demo. El AVD temporal y servicios de pruebas se limpiaron al terminar.
- Publicación parcial rechazada con código 1 por `python scripts/validar_catalogo.py --publicable`: **treinta sí permite lotes de tres, pero no alcanza 150**. Se conserva además el test del piloto de diez, que tampoco permite lotes completos.

Logs, láminas y huellas de APK/datos: `%LOCALAPPDATA%/EspaLearn/pruebas-catalogo-lote02/`, especialmente `resultado.json`, `android-build.log`, `python-tests.log` e `instrumentacion-completa.log`. Backend sin cambios en este lote; sus 66 pruebas locales/50 integraciones previas no se presentan como reejecutadas aquí.

## Demo y pendientes

- No se instaló esta compilación ni se migró el catálogo personal. La última actualización autorizada de demo sigue siendo la de [mapa V9](mapa-android.md), con respaldo y perfil conservados; su catálogo sigue siendo `prueba-3-v1`, no treinta.
- Al cierre, catálogo de demo `8080` respondió HTTP 200. `emulator-5554` no figuraba en ADB; no se inició ni reinició por cuenta propia y no se actuó sobre el dispositivo emparejado visible. No afirmar que su ventana sigue abierta a partir de notas anteriores.
- Quedan **120 fichas**, sus fuentes/arte/licencias y la integración aditiva compatible. Antes de ampliar la demo: catálogo final de 150, validación offline, migración/versionado aislados, continuidad histórica por tríos enteros, 50 nodos reales y 150/150 → repaso sin cobertura extra.
- Cobertura de lógica móvil con denominador explícito sigue pendiente. No se deduce del número de pruebas.
- Sin llamadas a Groq real, claves nuevas, commit/push, firma ni despliegue remoto. No se inventaron lecciones, evaluaciones o nuevos logros del alumno.
