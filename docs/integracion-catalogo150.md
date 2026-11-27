# Integración autorizada —150fichas/50nodos instalados

26/11/2026. Felipe autorizó avanzar con las150fichas y50nodos. La demo se actualizó coordinadamente a **V11 / `catalogo-150-v1`** y APK compatible, con respaldo fresco y preservación del estado restante.

## Conflicto inicial y decisión expresa

Preflight encontró un NORMAL activo de provisional-60-v1, sólo Descubrir confirmado, sin inicio pendiente. Se ofreció terminarlo o descartarlo. **Felipe eligió descartar únicamente ese incompleto con respaldo previo.** No se convirtió su versión ni se cerraron etapas automáticamente.

1. Respaldo completo SQL/APKanterior/archivosprivados: `%LOCALAPPDATA%/EspaLearn/respaldos/antes-descarte-para150-20261126-221748/`.
2. Una sola petición DELETE por el API existente; ausencia reconciliada mediante GET404 de negocio. Se eliminan ese recorrido, su Descubrir y datos dependientes conforme al contrato. La solicitud de inicio se conserva con FKNULL.
3. Comparación SQL excluyendo exactamente las filas autorizadas: todos los datos ajenos al activo, perfil y cobertura normal conservados. No se repitió DELETE ni se restauró la base.
4. Reporte privado: `pruebas-integracion150/descarte-autorizado.json`. La app se cerró temporalmente para copia consistente y se abrió al finalizar.

**Las comparaciones de la migración siguientes parten del estado posterior a ese descarte autorizado.** No significan que se haya conservado la etapa eliminada; su copia está en el respaldo anterior.

## Resultado real

- Backend demo loopback8080, MySQL3307 persistente, Pixel_6a/emulator5554. **150fichas activas /50nodos reales**, no cincuenta nuevos además de los veinte.
- Captura personal inspeccionada al abrir: «Catálogo de demostración», **3de150 palabras**, **1/50bloques**, perfil/marco conservados, footer Comenzar recorrido/Bloque2. La lista admite explorar futuros bloqueados; no se infiere inicio del bloque por desplazarse.
- No se inició ningún recorrido/repaso nuevo por el asistente. El cambio de denominador no borra las tres palabras ya completadas.
- Historial completado, versiones anteriores, cierres y feedback conservados. Tras una referencia a un ID descartado, Resumen puede consultar un normal completado real del mapa sin fabricar datos ni escribir otra referencia.
- Futuros sin palabras reservadas; el servidor sortea tres al comenzar y mantiene el trío durante las etapas. Repaso sólo al agotar150, fuera del camino, sin nodo51 ni cobertura extra.
- Groq explícitamente apagado, sin nuevo presupuesto ni clave. MySQL no reiniciado, app instalada con `adb install -r` y firma compatible; sin desinstalar/limpiar userdata.

## Publicación y cliente

- `db/demo/V11__catalogo_ciento_cincuenta.sql`:150filas de **otra versión**, para incorporar90IDs lógicos adicionales conservando las63filas de versiones3/60. Sólo perfil demo, INSERT aditivo; no UPDATE/DELETE/IGNORE ni edición de V10.
- [Snapshot150](../contenido/publicaciones/catalogo-150-v1/README.md) congela catálogo/arte exactos al generar, incluso metadatos previos a la activación. El estado vivo está en el índice/reporte, no se reescribe la instantánea al activar.
- `scripts/generar_catalogo_150.py --check` reproduce V11. `--escribir` opt-in crea nuevo o confirma idéntico y bloquea sobrescribir distinto. Guard150 completo; mantiene intacto generador/publicación60.
- `AppContainer` predeterminado catalogo-150-v1; regresiones de tres y sesenta usan versiones explícitas. Rótulo demo por identificador servido, no un logro/validación pedagógica.
- La lectura conserva sólo históricos completados de otras versiones. Referencia descartada confirmada404 puede retirarse; un completado del mapa queda consultable sin POST ni reemplazar una referencia persistida. No se permite retomar/adaptar un activo de otra versión.
- Room mantiene contenido por ID+versión. No se reescriben las cartas históricas Canvas con las nuevas OpenMoji ni se reutiliza una caché bajo versión incorrecta.

## Verificación

| Comprobación | Resultado |
|---|---|
| Python | **59 aprobadas**: publicación150, guard, reproducibilidad, snapshots y no sobrescritura |
| Android JVM | **193**, cero fallos/errores/omitidas; XML inspeccionados |
| Android instrumentadas | **21 aprobadas** en5556/Spring8082/MySQL temporal, GroqOFF |
| Lint | **0 errores,24advertencias**, sin actualizar dependencias |
| Backend | **66 locales +56 integraciones**, sin fallos/errores/omitidas, MySQL8.4.13 aislado |
| Clon REAL V10→V11 | **9tablas de valores previos/13lecturasHTTP** conservadas, historialFlyway previo idéntico, mapa150/50nodos |
| Demo real | Mismas9tablas/13lecturas del estado postdescarte conservadas incluso al abrir;150cartasHTTP comparadas campo a campo con inventario |

Backend real: conserva tríos completados de versiones3y60, descarta un activo60, completa los48normales restantes hasta150sin repetir IDs, termina repaso y verifica50nodos/sin51. Otro caso mantiene conflicto409si existe activo60. Se verifican las tres versiones y UTF-8.

Android real: normal3+repaso3, NORMAL60conDescubrir/descartado externamente, referencia local obsoleta, migración lógica150por el cliente predeterminado, Resumen/feedback histórico consultables, perfil/marco/identidad y cachés3/60/150. Abre un bloque150, confirmaDescubrir y retoma mismoUUID/etapa, sin POSTextra por consultar historia. El bucle local muestra150PNG y permite abrir créditos/licencia.

Primer intento instrumentado:20pasaron y uno esperaba `recorrido=null` después de descartar. Se alineó con la recuperación de consulta histórica prevista, fortaleciendo aserciones: mapa sin activo, mismo normal real consultable y referencia descartada nula. **No se ocultó el fallo**: `instrumentacion-intento1.log` y diagnósticos retenidos. Pasada completa final21aprobada.

La captura automatizada de prueba `catalogo150-mapa.png` coincidió con un frame de carga: no se presenta como evidencia visual de mapa listo. La captura personal posterior a instalación sí se abrió e inspeccionó. Estas pruebas no acreditan revisión nativa/pedagógica, aprendizaje ni cobertura≥80%.

## Respaldo y recuperación

- **Antes del descarte:** antes-descarte-para150-20261126-221748, con el incompleto todavía existente.
- **Antes de V11, posterior al descarte:** `%LOCALAPPDATA%/EspaLearn/respaldos/antes-catalogo150-V11-20261126-224205/`, SQL/APK/privados frescos.
- Artefactos desplegados inmutables: `%LOCALAPPDATA%/EspaLearn/demo/catalogo150-v11-20261126-224205/{recorridos.jar,app-debug.apk}`. No recompilar sobre el JAR abierto.
- PID/log/huellas/resultado de preservación: `%LOCALAPPDATA%/EspaLearn/pruebas-integracion150/demo-catalogo150-lista.json`.
- Captura personal privada inspeccionada: `demo-catalogo150-pantalla.png`, misma carpeta. No se copia el perfil personal al repositorio.
- Logs/build/clon/descarte/artefactos verificados: misma carpeta. No reutilizar actualizadores antiguos contra una versión ya migrada ni restaurar automáticamente una base anterior, que borraría datos posteriores.

V10 y V11 conservan sus checksums y entradas congeladas. Un cambio futuro de contenido necesita nueva versión/migración, no editar aplicadas. No se vuelve a pedir autorización para esta integración ya finalizada.

## Qué sigue pendiente

1. **[Cobertura ya medida](cobertura-logica-movil.md):89,08%líneas combinadas/69,98%sóloJVM**, alcancev1y≥80%líneas acordados antes de medir, ramas informadas. **Pendiente80%sólo unitarias/aceptación docente del indicador**, no sustituirlo por la combinación sin confirmación.
2. **[PanelGroqreal ya comprobado27/11](f3-panel-groq-real.md)** después de esta integración: cierreDescubrirporFelipe, etiqueta/captura/GROQpersistido,1intento259tokensinternos yrestauraciónOFF. No siguependiente ni se autoriza repetir. La integración150en sí no usóGroq.
3. **Prueba manual del flujo150**, revisión final/dispositivo/red objetivo y APKreleasefirmada/validada. Backend prueba recorrido completo150; no atribuir a Felipe esa ejecución manual.
4. **HTTPS/acceso protegido/despliegue**, arranque sin depender del PC/permisoLAN; no publicar un servidor demo sin autenticación o proxyGroq abierto.
5. **Contenido/cierre académico:** revisión nativa/pedagógica aún no realizada, procedencia de material físico de cámara histórico, coordinaciónClaudio/docente/AVA/llaveprivada/freeze/aportes reales.

No faltan fichas ni integración cuantitativa150/50. Sin commit/push, firma release o despliegue remoto. Estado del tema continúa active, sin nueva evidencia de dominio del alumno.
