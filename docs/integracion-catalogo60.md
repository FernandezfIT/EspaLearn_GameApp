# Integración autorizada — catálogo provisional de 60 (histórico)

> **Actualización posterior:** demoampliada a [V11/150fichas/50nodos](integracion-catalogo150.md). Se conserva este informe ysu snapshot/SQLV10 sin cambios de contenido. Los20nodos ylas90pendientes que siguen describen la instalación anterior, no el estado vivo; no volver a ejecutar su actualizador.

26/11/2026. Felipe pidió integrar las fichas y resumir pendientes. Aclarado el alcance, eligió **integrar las 60 disponibles en su demo como catálogo provisional**, sin cancelar el objetivo de150. Esta autorización sustituye la espera anterior hasta completar150; no rebaja el guard de publicación final.

## Resultado instalado

- Demo Windows, Pixel_6a / `emulator-5554`, Spring loopback8080 y MySQL3307 persistente: **V10**, catálogo **`provisional-60-v1`**, APK compatible.
- Sesenta fichas → **20 nodos reales**. Inicio inspeccionado después de instalar: «Catálogo provisional», **3 de60 palabras**, **1/20 bloques**, nodo1completado y bloque2disponible. No se inició recorrido/repaso por el asistente.
- Perfil, marco, historial, cierres y feedback anteriores conservados. Las tres palabras ya recorridas no se reinician ni se eligen como nuevas en el recorrido normal siguiente. El porcentaje baja porque aumenta el denominador, no por pérdida de avance.
- Los nodos futuros siguen sin asignación. El servidor sortea tres al comenzar y conserva el trío durante sus etapas; no hay selector de temas ni tríos prefijados por los paquetes editoriales.
- Groq explícitamente apagado. No se reinició MySQL, desinstaló/limpió la app, borró userdata ni expuso un servidor remoto.

## Cambios técnicos

- `db/demo/V10__catalogo_provisional_sesenta.sql`: **INSERT aditivo** exclusivo del perfil demo. No modifica V2/V5/V9, las tres fichas antiguas ni tablas de recorridos/cierres/feedback/presupuesto. No se usa UPDATE/DELETE/IGNORE para encubrir conflictos.
- `scripts/generar_catalogo_demo.py --provisional-60`: opt-in específico de60, validación de inventario y literales hex UTF-8. No conecta a ninguna base. `--check` comprueba el SQL sin escribirlo.
- [Entrada congelada de V10](../contenido/publicaciones/provisional-60-v1/README.md): catálogo y arte exactos al generar. Permite ampliar el índice editorial después sin reescribir el checksum de una migración aplicada. La instantánea conserva metadatos del momento anterior a la activación; el estado vivo está en el índice/reporte de demo.
- `validar_catalogo.py --publicable` **sigue exigiendo150**, aunque sesenta sea divisible entre tres. No se anuncia la demo provisional como publicación final.
- `AppContainer` usa provisional-60-v1 por defecto; los tests históricos de tres conservan inyección explícita. El rótulo provisional se deriva del identificador de versión servido.
- La lectura de Inicio conserva también el último **REPASO completado** de una versión anterior para Resumen, aunque no sea nodo del mapa. Esta excepción no permite retomar, cerrar ni descartar un activo de otra versión. Se mantienen el ID y el feedback histórico.
- Room mantiene entradas por ID+versión: las cartas viejas no se convierten en nuevas ni sustituyen silenciosamente su contenido.

## Pruebas y migración

| Comprobación | Resultado |
|---|---|
| Python | **44** aprobadas; guard final150, SQL aditivo reproducible, entrada congelada y regresiones editoriales |
| Android JVM | **192**, 0 fallos/errores/omitidas; XML inspeccionados |
| Instrumentación Android | **20** aprobadas en5556/Spring8082/MySQL temporal, con GroqOFF |
| Lint | **0 errores,24 advertencias**; sin actualizar dependencias |
| Backend | **66 locales +53 integraciones**, sin fallos/errores/omitidas, MySQL8.4.13 aislado |
| Clon real V9→V10 | Nueve tablas de datos previos y once lecturasHTTP conservadas; se añaden sólo60cartas y la filaFlyway10 |
| Demo real | Mismas nueve tablas previas y once lecturas conservadas antes/después y tras abrir; preferencias/archivos de perfil comparados |

El caso backend del catálogo real completa primero la versión de3, conserva un repaso anterior, amplía a60, recorre los19bloques restantes sin repetir IDs y completa repaso sin nodo21 ni cobertura extra. Verifica Unicode turco, contenido antiguo intacto y rechazo de un activo de otra versión.

El caso Android usa Retrofit/Room/DataStore reales: normal3+repaso3 previos, cambio al predeterminado60, perfil/marco/identidad, consulta histórica sin POST, apertura del bloque2, cierre de Descubrir y reanudación con mismo UUID; conserva caché antigua/nueva separadas. La prueba de gráficos muestra los60PNG. No son pruebas de conocimiento ni validación nativa/pedagógica.

![Catálogo provisional y consulta del bloque histórico en entorno aislado](evidencia/integracion-catalogo60.png)

Captura de pruebas con perfil sintético, no datos personales de Felipe. La ficha visible conserva las imágenes Canvas históricas de las tres palabras; no se reescribe su instantánea con OpenMoji.

## Respaldo y operación recuperable

- Respaldo fresco SQL/APKanterior/archivosprivados: `%LOCALAPPDATA%/EspaLearn/respaldos/antes-provisional60-V10-20261126-204458/`.
- JAR/APK **inmutables** en `%LOCALAPPDATA%/EspaLearn/demo/provisional60-v10-20261126-204458/`; no mantener abierto un JAR del directorio de compilación.
- PID, log, hashes y preservación real: `%LOCALAPPDATA%/EspaLearn/pruebas-integracion60/demo-provisional60-lista.json`.
- Logs de backend, instrumentación, Python final y clon: misma carpeta. `artefactos-verificados.json` corresponde al primer corte de43testsPython; el test adicional de instantánea dio44en `python-tests-final.log`, sin alterar SQL/JAR/APK verificados.
- Captura personal inspeccionada: `demo-provisional60-pantalla.png` en esa carpeta privada. No se atribuye a Felipe prueba manual del recorrido nuevo.

Preflight exigió ausencia de activo e inicio pendiente. Se comprobó firma compatible y se instaló con `adb install -r`. Se sustituyó sólo Spring por el artefactoV10 verificado y se compararon todas las cartas HTTP con el inventario.

**No restaurar automáticamente la base ni reutilizar el rollback anterior aV9.** Si hay un problema, inspeccionar reporte/schema/log y preservar la ampliación/historial. No ejecutar de nuevo V10 ni regenerarla con un inventario diferente.

## Lo que falta

1. **90 fichas** revisadas con arte/fuentes/licencias para llegar a150 y50nodos; después nueva versión/migración aditiva, nunca modificar V10 aplicada.
2. **Cobertura ≥80% de lógica móvil**, con denominador acordado e informe. El número de tests no equivale a cobertura.
3. **Groq real en el panel tras un cierre nuevo**: ya se verificó una frase real persistida en Resumen, no esa llegada en vivo. Requiere autorización y presupuestoFree acotado; en esta integración no se consumió Groq.
4. **Validación final de150/150 y repaso**, recorrido manual del catálogo nuevo, pruebas en dispositivo/red objetivo y de la APK final.
5. **F6:** APK release firmada/verificada, HTTPS/despliegue protegido y arranque sin depender del PC/permisoLAN. No publicar una demo sin autenticación ni un proxyGroq abierto.
6. **Cierre de contenido y académico:** revisión nativa/pedagógica no realizada, procedencia pendiente del material físico de cámara histórico, coordinación con Claudio/docente, condiciones/fecha AVA, llave por canal privado y freeze de entrega según el plan. No se inventan revisiones/aportes o dispensaEV3.

Sin commit/push, firma release, despliegue remoto ni nueva evidencia de dominio del alumno. Referencias: [plan EV3](plan-ev3-v2-funcional-groq.md), [lote03](f5-catalogo-lote03.md), [contrato del mapa](contrato-mapa-v1.md).
