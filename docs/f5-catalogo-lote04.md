# F5 — 90 fichas preparadas; demo de 60 sin cambios

**Corte editorial anterior:** después se completó [150/150preparadas](f5-catalogo-lote05.md). Los resultados/cantidades pendientes siguientes son históricos; la demo continúa60hasta nueva integración coordinada.

26/11/2026. Treinta fichas adicionales: animales, naturaleza y transporte. **Inventario editorial90/150, quedan60.** La demo continúa en `provisional-60-v1`/V10 con20nodos, no90palabras/30nodos. Esta tanda no genera migraciones, instala APK ni modifica progreso/historia.

## Entrega

- [Lote04](../contenido/lote-04-v1.json) de treinta entradas con español/apoyo turco, frase factual, imagen, dos opciones/ID esperado, fuentes y revisión registrada.
- [Verificación independiente y límites](../contenido/VERIFICACION-LOTE-04.md): tres consultas a researcher, originales DLE/TDK, remisiones y apoyos institucionales adicionales. Es verificación asistida por IA, no revisión de tres humanos ni certificación nativa/pedagógica.
- [Manifiesto del arte](../contenido/openmoji-lote04-manifest.json): treinta PNG originales OpenMoji17.0.0, commit fijo, autor/origen/tamaño/SHA-256. Nuevos344019bytes, total932994bytes de noventa PNG.
- [Índice editorial](../contenido/inventario-v1.json) versión editorial-90-v1, cuatro paquetes de trabajo; `activacion` permanece provisional-60-v1/V10. No se reescribieron los primeros60registros ni los módulos anteriores.
- Registro Android/descripciones/créditos ampliados a90; los30nuevos no se reciben en juego porque aún no pertenecen al catálogo habilitado por el backend.

Los grupos editoriales no fijan tríos ni agregan selector de temas. El sorteo al inicio y los futuros sin asignar de la demo se conservan. No confundir preparar vocabulario con completar palabras por el jugador.

## Decisiones de contenido

- León sin promesa de melena para todos los sexos; mono sin clasificación obsoleta ni cola universal; abeja sin generalizar miel/aguijón.
- Luna es el satélite, no mes; estrella selecciona la figura iconográfica con puntas, no un astro físico de cinco puntas. Los iconos son representaciones, no fotografías ni esquemas mecánicos completos.
- Hoja es vegetal, no papel. Árbol/flor no identifican especies por la silueta. No se imponen siete colores al arcoíris.
- Auto/moto se cotejaron siguiendo automóvil/motocicleta; son acortamientos según DLE. Avión no selecciona la acepción de ave.
- Roket espacial tiene apoyo primario de la Agencia Espacial Turca, no se atribuye esa acepción explícita al GTS. Motosiklet tiene una restricción de cilindrada en GTS que no se traslada a la frase/imagen ni se presenta como equivalencia irrestricta. Ambas salvedades quedan también en observacionLexica.
- Las frases de fuego/cohete son descriptivas, sin instrucciones de manipulación, construcción o conducción.

La exactitud factual se cotejó separadamente de los tests. No se validó reconocimiento por niños, frecuencia nativa, utilidad de distractores, eficacia pedagógica o accesibilidad exhaustiva.

## Inspección técnica de originales

Láminas abiertas por el agente principal después de descargar los PNG exactos; no se atribuye esa revisión visual a researcher ni a Felipe. Los rótulos externos son documentación, no vienen en los recursos usados en práctica.

![Animales del lote04](evidencia/catalogo-lote04-1.png)

![Naturaleza del lote04](evidencia/catalogo-lote04-2.png)

![Transportes del lote04](evidencia/catalogo-lote04-3.png)

Arte [OpenMoji](https://openmoji.org/), [CC BY-SA4.0](https://creativecommons.org/licenses/by-sa/4.0/): Guemil Project, Hilda Kalyoncu, Johanna Wellnitz, Kris Kowal, Liz Bravo, Lois Proksch, Nadja Grün, Ricarda Krejci, Robert Winslow, Ronja Bäurlen, Selina Bauder, Sofie Ascherl y Vanessa Boutzikoudi. Autoría por recurso/URL inmutable en el manifiesto; licencia completa y avisos offline. No se editaron artísticamente los PNG ni se atribuye esta licencia al código propio.

El metadato original de Nadja Grün usa ü descompuesta. Se conserva en el manifiesto, mientras los créditos muestran su forma NFC equivalente. El validador compara autoría canónicamente; **no elimina diacríticos ni normaliza silenciosamente fichas**. Hay pruebas positivas/negativas de esa distinción.

## Verificación ejecutada

```bash
python scripts/validar_catalogo.py
python scripts/generar_catalogo_demo.py --provisional-60 --check
python -m unittest discover -s scripts -p 'test_*.py' -v
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- **49 Python**, todas aprobadas. Incluyen conservación de los tres lotes previos, activación60 frente a inventario90, sentidos/observaciones del lote04, Unicode/autoría y controles previos.
- **192 unitarias Android**, cero fallos/errores/omitidas; XML inspeccionados. No son192tests nuevos ni cobertura medida.
- Debug y APK de instrumentación compiladas. **Lint0errores/24advertencias**, XML inspeccionado; sin cambiar dependencias.
- **20 instrumentadas** aprobadas: los90PNG se decodifican/muestran, créditos/licencia se consultan offline y se repite regresión del mapa/recorridos/repaso/descarte/reanudación/cambio3→60. Se amplió el bucle de imágenes, no el número de métodos instrumentados.
- AVD5556/Spring8082/MySQL temporal, GroqOFF; entorno de pruebas limpiado. El backend de prueba es el JARV10 ya verificado, sin recompilarlo. Sus66locales/53integraciones anteriores no se presentan como reejecutadas.
- `--publicable` rechaza90 por no alcanzar150, aunque sí permita lotes de tres. Se mantienen casos de rechazo de60,30 y10.
- V10 retenida reproduce exactamente el SQL de su snapshot60; checksum de la migración aplicada intacto. Primeras60fichas iguales a la publicación congelada; no se generóV11.

Logs, huellas, preparación, láminas y APKs verificadas: `%LOCALAPPDATA%/EspaLearn/pruebas-catalogo-lote04/`, especialmente `resultado.json`, `python-tests.log`, `android-build.log` e `instrumentacion-completa.log`. APKs conservadas como `app-editorial90-verificada.apk` y `app-editorial90-test.apk`: **son compilaciones de prueba con recursos90, no una activación del catálogo90**.

## Demo y pendientes

No se reinstaló ni reinició la demo, no se migró MySQL y no se intervino su perfil. Al cierre, backend8080 respondió200 con60fichas y emulator5554 seguía conectado. No se infiere que el usuario haya realizado un recorrido manual nuevo ni se afirma su progreso actual a partir de una captura anterior.

Quedan **60 fichas** para150. Después, publicación completa/versionado/migración aditiva y pruebas finales de150/50nodos y repaso; no modificar V10 aplicada ni su [entrada congelada](../contenido/publicaciones/provisional-60-v1/README.md). La [demo integrada60](integracion-catalogo60.md) continúa siendo la instalada.

Se conservan pendientes cobertura≥80%lógicamóvil con denominador explícito, panelGroqrealtrascierre nuevo, validación final/dispositivo/APKreleasefirmada/HTTPSprotegido y cierre de contenido/académico. Sin llamadas a Groq real, claves nuevas, Git de escritura, despliegue remoto o evidencia inventada de aprendizaje.
