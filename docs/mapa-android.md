# Mapa Android — integrado y verificado en aislamiento

**Actualización vigente:** [V11/catálogo150/50nodos reales instalado](integracion-catalogo150.md), tras descarte expresamente autorizado yrespaldado de un incompleto60. Inspección alabrir3/150y1/50, perfil/marco/feedback/completados conservados. Cliente predeterminado`catalogo-150-v1`; no instalarlo contra un JAR que sólo sirva3/60. 193JVM/21instrumentadas ybackend66locales/56ITaprobados,50nodos+repaso sin51probados con150fichas reales. Cobertura/release/Groqpanelreal/manual150 pendientes. V9/V10ymétricas siguientes son antecedentes históricos.

26/11/2026. Continuación del [backend de mapa V9](contrato-mapa-v1.md) y de la [maqueta aprobada](maquetas/README.md). **La pantalla Compose ya está implementada y conectada a datos reales de Spring.** Después de esa verificación, Felipe autorizó actualizar la demo personal: **ya está en V9 con la APK nueva**, abierta en Pixel_6a. Detalle del respaldo y las comparaciones al final; la prueba manual del mapa por Felipe sigue pendiente.

## Qué quedó conectado

- Retrofit `GET /api/v1/aprendices/{id}/mapa?version=...`, DTO nullable y modelos de dominio que validan UUID, versión, secuencia, cobertura, asignaciones e identidad de cada recorrido.
- Inicio utiliza la instantánea del mapa como fuente de progreso/ruta. No mezcla otra consulta de progreso anterior para inventar nodos. Se mantiene la reconciliación de la solicitud de inicio exacta antes de leer el mapa.
- Los completados pueden conservar su versión original; los activos deben coincidir con la versión actual. Referencias gráficas desconocidas o datos incoherentes bloquean la carga, no se presentan como un mapa nuevo.
- Consulta de un nodo histórico en una ficha inferior, con sus tres palabras y etapas, sin POST, selección nueva ni modificación de la referencia local al último recorrido.
- Camino vertical virtualizado, conexión serpenteante, estados completado/en curso/disponible/bloqueado y aro por etapas confirmadas. Un catálogo de tres tiene **un nodo**, no 50 ficticios.
- Tocar un nodo abre la ficha; el botón inferior es una acción explícita para comenzar o continuar directamente. Un disponible no tiene palabras hasta iniciar. Los mapas cortos se centran, sin rellenarlos con nodos inventados.
- REPASO activo fuera de los nodos normales; al retomarlo se conserva su tipo. Cobertura y logro no se incrementan por repasar.
- Perfil, marco, último Resumen, actualización y créditos se conservan bajo **Opciones**; el Resumen existente sigue disponible. Descartar sólo incompleto, con confirmación, mantiene su semántica y reconciliación.
- Carga/error no significan ausencia de historial. Si se conserva una instantánea previa tras un fallo, se identifica como último estado consultado y se deshabilitan las acciones hasta actualizar.

## Archivos principales

- `domain/ev3/MapaRecorridos.kt`: asignaciones, nodos y validación del conjunto.
- `data/remote/MapaDto.kt` y `RecorridosApi.kt`: contrato JSON no confiable.
- `repository/VerticalRepository.kt`: carga de mapa y conservación de identidad/historial.
- `viewmodel/RecorridoViewModel.kt`: reanudación del tipo activo sin cambiarlo a NORMAL.
- `ui/screens/recorrido/MapaRecorridoScreen.kt`: mapa, ficha, acciones, opciones y error.
- `ui/screens/recorrido/RecorridoScreen.kt`: delega Inicio al mapa y conserva Resumen.

Las rutas anteriores se entienden bajo `app/src/main/java/com/example/espalearn/`. No hay una segunda autoridad de avance en Room o DataStore.

## Evidencia

![Mapa Android y ficha de un recorrido real en la base aislada de pruebas](evidencia/mapa-android.png)

Capturas del NavHost real con la misma estructura Scaffold/márgenes que MainActivity, en una Activity de instrumentación. Son de Android, no del HTML. El perfil mostrado es ficticio; la base tiene un fixture aislado de seis fichas del piloto y dos nodos. Las tres palabras del segundo bloque proceden del sorteo real sobre las que quedaban pendientes, no de un panel prefijado.

Las imágenes son recursos OpenMoji originales, sin modificaciones artísticas, reescalados al dibujarlos: CC BY-SA 4.0, Miriam Vollmeier, Liz Bravo y Marius Schnabel. Créditos/licencia consultables en la app y [manifiesto de procedencia](../contenido/openmoji-manifest.json).

## Verificación ejecutada

| Comprobación | Resultado |
|---|---|
| `:app:testDebugUnitTest` | **190 pruebas**, 0 fallos/errores/omitidas; XML inspeccionados. |
| `:app:assembleDebug :app:assembleDebugAndroidTest` | APKs compiladas correctamente. |
| `:app:lintDebug` | **0 errores, 24 advertencias**; sin advertencias nuevas del mapa. |
| Instrumentación contra Spring V9/MySQL aislado | **19 casos aprobados** en la pasada final; log inspeccionado. |

Cobertura de las pruebas nuevas:

- Rechazo de enums/campos/UUID inválidos, nodos no consecutivos, palabras futuras asignadas, repeticiones de cobertura o identidad, metadatos desordenados y repaso incoherente.
- Conservación de versión histórica completa, ausencia de fallback a mapa vacío ante error y aviso explícito si el servidor no dispone del endpoint.
- Consulta de históricos sin crear recorridos/cambiar la última referencia; reanudación del REPASO activo usando el tipo de la instantánea.
- UI de 50 nodos con datos ficticios: desplazamiento, candados sin asignación, consulta sin repetición y acciones inhabilitadas tras fallo de lectura.
- Acción principal visible con fuente al doble y altura compacta. No equivale a accesibilidad o adaptabilidad exhaustiva.
- **Vertical real de seis fichas:** consultar candado sin POST, completar un recorrido, consultar su trío histórico sin nueva alta, comenzar el segundo desde la ficha, confirmar Descubrir, verificar ausencia de palabras normales repetidas y volver/retomar el mismo recorrido.
- Regresión del flujo de tres palabras, respuestas de inicio/cierre perdidas tras commit, repaso, descarte y reapertura de almacenes.

La suite usa el AVD exclusivo `EspaLearn_F4_Verificacion` (`emulator-5556`, limpiado antes de cada pasada), Spring `127.0.0.1:8082`, MySQL 8.4.13 temporal y `espalearn_test`. Groq apagado, sin clave. El fixture `mapa-android-6-v1` se inserta sólo en esa base y no modifica migraciones aplicadas ni activa un catálogo nuevo en la demo.

Comandos de compilación desde la raíz:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

La instrumentación opt-in requiere servidor V9 de pruebas y el fixture de seis; no apuntar a la base del usuario. Se ejecutó con `runBackendTests=true` y `backendTestUrl=http://10.0.2.2:8082/`. Script de esta máquina, logs de intentos y capturas originales en `%LOCALAPPDATA%/EspaLearn/pruebas-mapa-android/`. El JAR utilizado es el de `pruebas-mapa-backend/recorridos-mapa-it.jar`, con la evidencia backend previa de 66 locales/50 integraciones.

### Incidencias de las pasadas y límites

Se adaptó el helper de instrumentación: el botón principal ya no vive dentro de una columna desplazable, sino en un pie fijo. También se espera habilitación y visibilidad frente a contenido remoto que puede aparecer en Resumen. No se reitera un clic/POST ni se aumentan timeouts HTTP para forzar un éxito. Los fallos previos y sus logs se conservan; la pasada final completa confirmó 19 casos.

Al retomar faltaba el APK principal en outputs; se reconstruyeron ambos APKs y el script ahora comprueba los artefactos antes de arrancar el entorno. Las capturas se revisaron y se ajustaron centrado de mapas cortos, etiqueta de continuación y márgenes del test para corresponder a Scaffold.

Todavía no se probó aquí la release firmada, dispositivo físico, rendimiento con catálogo editorial completo, TalkBack exhaustivo ni Groq real en el panel. 190 pruebas no representan un porcentaje de cobertura.

## Demo personal actualizada y lista — 26/11/2026

Felipe autorizó actualizar servidor y APK conservando sus datos. El preflight detectó Pixel_6a en estado ADB offline; no se migró ni instaló nada hasta recuperarlo. Con autorización adicional se cerró por su consola y arrancó en frío **sin Wipe Data ni carga de snapshot**, conservando userdata.

Respaldo fresco SQL/APK anterior/archivos privados en `%LOCALAPPDATA%/EspaLearn/respaldos/antes-mapa-V9-20261126-155413/`. Artefactos de ejecución congelados en `%LOCALAPPDATA%/EspaLearn/demo/mapa-v9-20261126-155413/`, para no bloquear ni sobrescribir el JAR de pruebas al recompilar.

- Se detuvo sólo el Spring anterior de la demo y se arrancó el JAR verificado en loopback 8080. Flyway V9 confirmada; MySQL no se reinició.
- Las nueve tablas de datos conservaron los valores de sus columnas previas. Los registros Flyway anteriores quedaron idénticos; se añadió V9 y su orden normal.
- Once lecturas HTTP existentes de catálogo/progreso/activo/recorridos/feedback fueron idénticas antes/después y también tras abrir Inicio. El presupuesto Groq no cambió.
- Certificados APK anterior/nueva compatibles. Se instaló con `adb install -r`, sin desinstalar ni limpiar datos. Preferencias y archivos de perfil idénticos antes de abrir; después se comprobaron las preferencias no operativas del perfil y los datos SQL.
- Inicio abierto y captura/jerarquía inspeccionadas: perfil/avatar/marco conservados, **Palabras recorridas: 3 de 3**, un nodo normal completado y **Comenzar repaso** habilitado. El asistente no pulsó nodos ni inició recorridos.

Informe con PID, log, huellas y rutas en `%LOCALAPPDATA%/EspaLearn/pruebas-mapa-android/demo-mapa-v9-lista.json`; captura personal local en `demo-mapa-v9-pantalla.png`. El servidor queda en marcha y Groq permanece explícitamente apagado. No restaurar automáticamente una base ni usar el rollback antiguo previo a V9.

**Prueba manual pendiente:** tocar el nodo 1 para consultar sus tres palabras/etapas, cerrar la ficha y, si desea jugar, iniciar Repaso fuera del camino; conservar 3/3, perfil y marco. El mapa tiene un nodo porque la demo contiene tres palabras, no 50 ficticios.

Después continuar el catálogo: diez fichas preparadas, faltan 140, integración aditiva con nueva versión y cobertura móvil medida. No hubo commit/push, release firmada, despliegue remoto ni llamadas a Groq real.
