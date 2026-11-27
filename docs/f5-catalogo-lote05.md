# F5 — inventario editorial de150 preparado; demo60 (corte histórico)

> **Actualización posterior:** [150fichas/50nodos integrados e instalados](integracion-catalogo150.md) enV11/`catalogo-150-v1`. Los resultados/ausencia de despliegue que siguen son del cierre editorial anterior. No quedan90porintegrar; el índice declara ahora activación150. V10/V11ysnapshots inmutables, revisión nativa/pedagógica/cobertura/release pendientes.

26/11/2026. Se completan las sesenta fichas pendientes en el lote05. **150/150 preparadas, sólo60 activadas en la demo**. Las90de lotes04/05 todavía no se integran al servidor. No se anuncian50nodos activos ni150palabras recorridas por preparar el inventario.

## Entrega

- [Inventario editorial150](../contenido/inventario-v1.json), cinco módulos:10+20+30+30+60. Primeras90fichas/módulos conservados; `activacion` sigue provisional-60-v1/V10. La versión editorial es editorial-150-v1, no el catálogo habilitado por el backend.
- [Sesenta fichas del lote05](../contenido/lote-05-v1.json): cuerpo, herramientas, alimentos, entorno, animales, instrumentos/aparatos. Opciones por ID, español/turco, hecho editorial, imagen y fuentes por ficha.
- [Verificación independiente y límites](../contenido/VERIFICACION-LOTE-05.md): seis consultas a researcher y dos seguimientos, originales DLE/TDK y fuentes institucionales/museísticas complementarias. No revisión de ocho personas, traducción certificada o validación nativa/pedagógica.
- [Arte del lote05](../contenido/openmoji-lote05-manifest.json): sesenta PNG originales618×618 OpenMoji17.0.0, mismo commit fijo, autores/origen/SHA-256. Nuevos600037bytes; total1533031bytes de150PNG.
- Registro Android/descripciones/créditos para150, licencia completa offline; no sustituye Canvas ni instantáneas históricas. El APK de pruebas sigue usando la versión60 por defecto: añadir recursos no activa datos remotos.

No hay selector de temas ni tríos prefijados: los grupos son trabajo editorial. En juego el servidor sortea al comenzar cada recorrido y conserva sus tres palabras durante las etapas. La futura ruta final tendrá50nodos si se integra150, no50adicionales a los20 actuales.

## Decisiones verificadas

- **Ampolleta**, sentido chileno de bombilla eléctrica, no ampolla de vidrio ni utensilio para sorber. Candado/Asma kilit y Cámara/Fotoğraf makinesi tienen compuestos completos en TDK; no se inventaron entradas.
- Serrucho/Testere y escalera/Merdiven son apoyos contextuales más generales, no identidad de subtipos. Brazo usa un brazo flexionado, no un músculo aislado.
- Frases corregidas y verificadas: «El huevo de ave tiene cáscara», «El arroz se usa como alimento», «El televisor muestra imágenes» y «El pulpo es un molusco». No se afirma que arroz blanco esté siempre cocido ni se pide contar brazos no inequívocamente visibles en un icono estilizado.
- Nube–tierra para Rayo/yıldırım; no confundir descarga con luz/şimşek ni alta tensión como sinónimo meteorológico. Planeta sin lista antigua de Plutón ni anillos/superficie sólida universales.
- Koala marsupial, pingüino ave, delfín/ballena mamíferos, tiburón pez. Panda selecciona panda gigante; los colores/hábitats/dietas no se universalizan.
- Tambor/Trampet corresponde al subtipo pequeño con palillos; no a todo tambor. Guitarra eléctrica/reloj de pulsera/playa con sombrilla/isla con palmera son ejemplos, no atributos universales.

Las frases son hechos por sentido, no instrucciones de salud, uso de herramientas, electricidad, cocina o riesgos naturales. No se validaron reconocimiento infantil, eficacia didáctica, frecuencia nativa o accesibilidad exhaustiva.

## Láminas inspeccionadas

El agente principal abrió las seis láminas de PNG exactos. Los rótulos externos son documentación, no parte del recurso de práctica. Researcher contrastó texto/metadatos, no realizó esta inspección; tampoco se atribuye a Felipe.

![Cuerpo](evidencia/catalogo-lote05-1.png)

![Objetos](evidencia/catalogo-lote05-2.png)

![Alimentos](evidencia/catalogo-lote05-3.png)

![Entorno](evidencia/catalogo-lote05-4.png)

![Animales](evidencia/catalogo-lote05-5.png)

![Instrumentos y aparatos](evidencia/catalogo-lote05-6.png)

Arte [OpenMoji](https://openmoji.org/), [CC BY-SA4.0](https://creativecommons.org/licenses/by-sa/4.0/). Autores de este lote: Daniel Utz, Evelyn Soos, Guemil Project, Hilda Kalyoncu, Jonas Dunkel, Jonas Roßner, Julian Grüneberg, Kai Wanschura, Kris Kowal, Laura Humpfer, Laura Schießer, Lisa Schulz, Liz Bravo, Marius Schnabel, Martin Wehl, Miriam Vollmeier, Niklas Kuntz, Rana Cakir, Sam Eckert, Selina Bauder, Sina Schulz, Sofie Ascherl, Vanessa Boutzikoudi y Yasmin Abdullahi. Atribución por código/URL en el manifiesto, avisos/licencia completa offline. Sin edición artística de originales; no se atribuye la licencia gráfica al código propio.

## Comprobaciones ejecutadas

```bash
python scripts/validar_catalogo.py --publicable
python scripts/generar_catalogo_demo.py --provisional-60 --check
python -m unittest discover -s scripts -p 'test_*.py' -v
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- **53 pruebas Python** aprobadas. El guard offline ahora acepta150 completas y sigue rechazando10/30/60/90; una última ficha sin revisión registrada sigue bloqueada. Conservación de módulos anteriores, decisiones semánticas/compuestos y controles de PNG/hash/autoría/licencia/rutas.
- **192 unitarias Android**, cero fallos/errores/omitidas, XML inspeccionados. No son192pruebas nuevas ni un informe de cobertura.
- Build debug/APK de instrumentación correctas. **Lint0errores/24advertencias**, XML inspeccionado, sin cambiar dependencias.
- **20 instrumentadas** aprobadas. Los150PNG se decodifican y muestran con su descripción, créditos/licencia offline, más regresión de mapa, normal, repaso, descarte, reanudación y transición3→60. La cantidad de métodos sigue20: creció el bucle de imágenes.
- AVD5556/Spring8082/MySQL temporal, GroqOFF; entorno aislado limpiado. JARV10 ya verificado para la regresión: backend sin cambios,66locales/53integraciones anteriores no reejecutadas aquí.
- **V10/snapshot60 intactos:** el generador reproduce el SQL aplicado y su checksum previo; primeras60fichas iguales a publicación congelada. No se generóV11 ni se editaron migraciones aplicadas.

`--publicable` significa que pasan las comprobaciones offline de cantidad/integridad/revisión registrada. **No es aprobación nativa/pedagógica, despliegue, importación automática ni progreso del jugador.**

Logs, preparación, huellas, láminas y APKs verificadas: `%LOCALAPPDATA%/EspaLearn/pruebas-catalogo-lote05/`, especialmente `resultado.json`, `python-tests.log`, `android-build.log` e `instrumentacion-completa.log`. APKs guardadas como `app-editorial150-verificada.apk` y `app-editorial150-test.apk`: recursos150, catálogo remoto todavía60.

## Demo y siguiente bloque

La demo no se reinstaló, migró ni reinició en esta tanda. Al cierre, backend8080 respondía200 con60fichas y emulator5554 estaba conectado; no se infiere progreso actual o prueba manual del usuario desde una captura anterior. Siguen la instalación y el [respaldo de integración60](integracion-catalogo60.md).

**Ya no faltan fichas por preparar.** Falta integrar las90restantes mediante nueva versión/snapshot/migración aditiva y APK coordinados, probar los50nodos reales/150→repaso y continuidad de todos los tríos históricos. Primero revisar activo/inicio pendiente de la versión60; no adaptarlos/descartarlos automáticamente. Ensayo aislado y clon real, después respaldo fresco y actualización autorizada. No modificar [V10/publicación60](../contenido/publicaciones/provisional-60-v1/README.md).

Se conservan pendientes cobertura≥80%lógicamóvil con denominador/informe, panelGroqrealtrascierre nuevo, validación manual/dispositivo/versión final, APKreleasefirmada/HTTPSprotegido/arranque sinPC y cierre de contenido/académico. Sin Groq real, nuevas claves, commit/push, firma/despliegue remoto o aprendizaje atribuido.
