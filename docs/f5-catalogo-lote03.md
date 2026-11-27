# F5 — inventario editorial ampliado a 60 de 150

**Informe histórico de preparación.** Las sesenta se [integraron después con autorización en la demo provisional](integracion-catalogo60.md), V10/20nodos, conservando datos. Las afirmaciones de no activación y métricas siguientes corresponden al corte editorial anterior; la evidencia vigente es192unitarias/20instrumentadas/44Python.

26/11/2026. Treinta fichas adicionales de objetos cotidianos, escuela, juego y ropa. **No se activa el inventario en MySQL, no se reinstala la demo ni se declara F5 completo.** Quedan noventa fichas y la integración aditiva.

## Entrega y fuentes

- [Índice del inventario](../contenido/inventario-v1.json), versión editorial `editorial-60-v1`: piloto 10 + lote 02 de 20 + [lote 03 de 30](../contenido/lote-03-v1.json). No reescribe ni reordena las fichas de los lotes anteriores.
- [Verificación independiente retenida](../contenido/VERIFICACION-LOTE-03.md), con DLE/TDK por sentidos, remisiones y discrepancias resueltas. Es revisión asistida por IA, no traducción certificada, revisión humana/nativa o validación pedagógica.
- [Manifiesto gráfico del lote 03](../contenido/openmoji-lote03-manifest.json): treinta PNG originales 618×618 OpenMoji 17.0.0 del mismo commit fijo, URL de origen, autor y SHA-256. Nuevos recursos: **258.160 bytes**; total de sesenta: **588.975 bytes**.
- Registro Android para sesenta claves `openmoji_*`, descripciones locales y créditos/licencia offline. No sustituye las claves Canvas ni las instantáneas históricas de la demo.
- El validador ahora exige también que el **código gráfico concreto** figure en los créditos: encontrar el nombre de un autor conocido no basta para atribuir una imagen nueva.

Los grupos de trabajo editorial **no son tríos prefijados ni un selector de temas**. El servidor sigue sorteando tres palabras al comenzar cada recorrido y conservándolas durante sus tres etapas. Los nodos futuros permanecen sin asignar. No se dibujan veinte nodos en la demo por tener sesenta fichas preparadas fuera del servidor.

### Decisiones posteriores a la revisión

- **Mochila → bufanda:** TDK no devolvió una entrada completa de sırt çantası. La equivalencia tiene otros apoyos, no se declara falsa; se reserva en esta tanda y se incorpora bufanda/Atkı con cotejo completo.
- **Camiseta → vestido:** el PNG 1F455 tiene cuello y botones, aunque su etiqueta sea t-shirt. Se descartó por correspondencia visual discutible y se verificó vestido/Elbise con 1F457. Se describe la prenda física de una pieza terminada en falda, no exclusividad por sexo.
- **Cuaderno → sobre:** 1F4D3 muestra NOTE y la alternativa 1F4D4 muestra NOTES. Cambiar de metadatos no elimina el texto del dibujo. Se reserva cuaderno sin negar su equivalencia Defter; se incorpora Sobre/Zarf, sentido de envoltura para cartas, con 2709 sin rótulos.
- **Lápiz:** Kurşun kalem precisa el sentido de grafito; no se presenta el genérico kalem como equivalente específico de todas las clases de lápiz.
- **Libro:** se usa el hecho de las hojas encuadernadas, sin exigir un número de hojas ni extrapolar al libro electrónico.

Los candidatos rechazados y sus láminas iniciales se conservaron en la carpeta local de pruebas, fuera del paquete Android. No se editaron artísticamente los originales aceptados para quitarles rótulos.

## Láminas técnicas

Composiciones documentales con rótulos externos; no son pantallas de la app ni palabras incrustadas en los PNG de práctica. Abiertas e inspeccionadas por el agente principal, no por Felipe ni por niños.

![Diez objetos de hogar](evidencia/catalogo-lote03-1.png)

![Diez objetos de uso cotidiano y escuela](evidencia/catalogo-lote03-2.png)

![Diez objetos y prendas](evidencia/catalogo-lote03-3.png)

Arte [OpenMoji](https://openmoji.org/), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/): Jonas Roßner, Laura Humpfer, Laura Schießer, Lisa Schulz, Liz Bravo, Marius Schnabel, Rana Cakir, Sam Eckert, Sina Schulz, Tonia Reinhardt y Vanessa Boutzikoudi para este lote. Atribución por recurso y fuentes inmutables en el manifiesto; licencia completa en la app. La licencia gráfica no se atribuye al código propio. Inspección técnica no acredita reconocimiento pedagógico de las siluetas ni accesibilidad exhaustiva.

## Verificación ejecutada

```bash
python scripts/validar_catalogo.py
python -m unittest discover -s scripts -p 'test_*.py' -v
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- **39 pruebas Python**, todas aprobadas. Conservación de ambos lotes anteriores, Unicode turco, decisiones de revisión del lote 03, atribución por código y controles previos de estructura, rutas, hashes, fuentes registradas y licencia.
- **190 unitarias Android**, 0 fallos/errores/omitidas; XML inspeccionados. Son el total actual, no 190 nuevas.
- Build debug y APK de instrumentación correctas. Lint: **0 errores y 24 advertencias**, XML inspeccionado; sin cambiar dependencias.
- **19 instrumentadas**, todas aprobadas: los sesenta PNG se decodifican y muestran con descripción local; créditos/avisos/licencia accesibles sin backend. Se repite también la regresión de mapa, perfil/contenedor, normal, repaso, descarte y reanudación.
- Aislamiento: AVD `emulator-5556`, Spring `8082`, MySQL temporal y Groq apagado. Servicios/AVD de pruebas limpiados. No se escribió ni instaló en `emulator-5554`.
- `--publicable` conserva código 1 esperado: sesenta permite lotes de tres, pero **no alcanza exactamente 150**. Permanecen los casos específicos de treinta y diez, este último también rechazado por divisibilidad.

Logs, láminas iniciales/finales, candidatos rechazados, preparación y huellas: `%LOCALAPPDATA%/EspaLearn/pruebas-catalogo-lote03/`, especialmente `resultado.json`, `python-tests.log`, `android-build.log` e `instrumentacion-completa.log`. Se conservaron además las APK exactas verificadas como `app-catalogo60-verificada.apk` y `app-catalogo60-test.apk`; sus SHA-256 coinciden con el reporte. No se instalaron en la demo.

El backend no cambió: sus 66 pruebas locales/50 integraciones anteriores no se presentan como reejecutadas aquí. Las pruebas automáticas no certifican hechos lingüísticos, traducciones nativas ni cobertura de lógica móvil.

## Demo y siguiente paso

Antes de esta tanda, Felipe pidió abrir la app: se inició Pixel_6a sin borrar userdata y se inspeccionó Inicio con perfil/marco y 3/3; captura local `pruebas-mapa-android/demo-abierta-20261126-1838.png`. No se inició un recorrido ni se infiere una prueba manual completa del mapa.

Tras este bloque editorial, `emulator-5554` sigue conectado y el catálogo de demo `8080` respondió HTTP 200. Sigue la última instalación autorizada del mapa V9, catálogo `prueba-3-v1` de tres palabras/un nodo. No se migró MySQL ni se reinstaló esta compilación de sesenta recursos en la demo.

Siguiente: **90 fichas** con fuentes/arte/licencias. Después, publicación de inventario completo de 150, migración aditiva/versionado y compatibilidad histórica probados en aislamiento, 50 nodos reales, continuidad de datos y 150/150 → repaso sin cobertura adicional. Una futura ampliación de demo requiere respaldo fresco y actualización coordinada, no reutilizar ciegamente el rollback previo a V9.

Cobertura medida con denominador explícito sigue pendiente. Sin Groq real, claves nuevas, commit/push, firma, despliegue remoto ni nuevos logros de aprendizaje atribuidos al alumno.
