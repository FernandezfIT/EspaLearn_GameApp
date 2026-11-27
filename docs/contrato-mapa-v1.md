# Mapa v1 — contrato y lectura real del historial

**Ampliación posterior:** [V10/provisional-60-v1 integrado](integracion-catalogo60.md), sin cambiar este endpoint ni reescribir orden/historia. V10 sólo añade contenido demo. El prefijo editorial `provisional-` identifica una versión no final y el cliente muestra el aviso; no añade un campo JSON nuevo ni inventa cantidad de nodos. Las referencias de instalaciónV9 siguientes son antecedentes.

26/11/2026. Felipe aprobó visualmente la maqueta y pidió avanzar. **Backend del mapa y orden persistido implementados.** Después se integró [la pantalla Android](mapa-android.md), con 190 unitarias/19 instrumentadas aprobadas en aislamiento. La demo personal se actualizó después con autorización: JAR V9 y APK compatible, respaldo fresco y datos conservados. Inicio ya abierto para prueba manual; ver la evidencia Android enlazada.

## GET de lectura

`GET /api/v1/aprendices/{aprendizId}/mapa?version={versionCatalogo}`

UUID de identidad demo, no autenticación. Respuesta `200` con `Cache-Control: no-store`. No crea aprendiz, recorrido, solicitud, selección, feedback ni presupuesto. Lectura transaccional REPEATABLE_READ para proyectar una instantánea coherente durante inicio/cierre/descarte concurrentes.

| Campo | Significado |
|---|---|
| `versionCatalogo` | Versión solicitada para la ruta. |
| `totalPalabras` | Entradas reales de esa versión; debe permitir lotes completos de tres. |
| `completadasUnicas` | IDs cubiertos por los recorridos normales completos representables. No cuenta etapas ni repaso. |
| `primerRecorridoCompletado` | Existe un normal completado, incluso de otro catálogo; conserva la elegibilidad del marco. |
| `bloques` | Lista numerada 1…total/3, ascendente; Android puede dibujar el camino hacia arriba. |
| `repasoDisponible` | Se cubrió todo el catálogo mediante normales. Un repaso activo tiene prioridad de reanudación. |
| `repasoActivo` | Asignación del REPASO activo o null; fuera de los nodos normales. |

Cada bloque tiene `numero`, `estado` y `asignacion`:

| Estado | Asignación |
|---|---|
| `COMPLETADO` | Recorrido NORMAL real y sus tres palabras. |
| `EN_CURSO` | Único NORMAL activo y sus etapas confirmadas. |
| `DISPONIBLE` | null. Sólo el siguiente bloque puede comenzar. |
| `BLOQUEADO` | null. No hay trío asignado ni palabras por anticipado. |

`asignacion` contiene:

- `recorrido`: DTO existente, con UUID, versión original, tipo, estado, `palabraIds` y `etapasConfirmadas` en orden.
- `palabras`: tres elementos en ese mismo orden con `palabraId`, `textoEspanol` e `imagenClave`. No incluye opciones, respuesta correcta ni resultados individuales.

No se envía una asignación vacía ficticia para un futuro. El número de nodo no sustituye al UUID ni se utiliza para elegir palabras en un POST. La mutación de inicio sigue usando el contrato idempotente existente y el sorteo sólo sucede al comenzar.

Ejemplo de respuesta sin historia para **un catálogo ilustrativo de seis entradas**, no activado por esta documentación:

```json
{
  "versionCatalogo": "ejemplo-6-v1",
  "totalPalabras": 6,
  "completadasUnicas": 0,
  "primerRecorridoCompletado": false,
  "bloques": [
    {"numero": 1, "estado": "DISPONIBLE", "asignacion": null},
    {"numero": 2, "estado": "BLOQUEADO", "asignacion": null}
  ],
  "repasoDisponible": false,
  "repasoActivo": null
}
```

Con la demo actual hay **un nodo**, no 50 ficticios. Un catálogo real de 150 produce 50. Consultar el mapa no prepara ni publica ese catálogo.

## Orden estable — migración V9

`V9__orden_mapa.sql` añade `recorridos.orden_mapa`, índice único `(aprendiz_id, orden_mapa)` y restricción de orden positivo sólo para NORMAL cuando no es null.

- Rellena una vez los normales existentes por aprendiz, ordenados por `creado_en, id`.
- No toca UUID, palabras, etapas, perfil, cierres, solicitudes, feedback ni contabilidad Groq.
- Los inicios normales nuevos reciben `MAX(orden_mapa)+1` bajo el bloqueo por aprendiz ya existente; repaso conserva null.
- Reintentos recuperan el mismo recorrido/orden. Descartar el activo libera esa posición: no crea un hueco ni desplaza completados.
- Después del relleno inicial no se ordenan nodos por reloj: un inicio posterior con fecha anterior no mueve los nodos confirmados.
- La numeración visible es la proyección de los normales relevantes para la versión solicitada, no `completadasUnicas/3` utilizado para inventar identidad.

**Compatibilidad con un ejecutable antiguo:** la columna acepta null para no romper automáticamente sus inserciones. Un NORMAL sin orden persistido hace que el mapa responda conflicto, no que fabrique un ordinal. No mezclar ejecutables viejos/nuevos ni restaurar automáticamente una base sobre datos posteriores; cualquier revisión/relleno requiere coordinación explícita y respaldo.

## Versiones e integridad

- Un trío NORMAL completado de una versión anterior puede ocupar un nodo de la nueva si **sus tres IDs editoriales** están en el catálogo solicitado. Se mantienen UUID, versión original, orden del lote y metadatos históricos.
- Un trío completamente ajeno se conserva en la base pero no se cuenta en la ruta actual.
- Un solapamiento de una o dos palabras devuelve `409 MAPA_INCOMPATIBLE`: no dividir el recorrido ni borrar su historia.
- Repetición de cobertura normal, órdenes nulos/invertidos, lote inválido, carta asignada incompleta, etapas incoherentes o repaso activo sin cobertura completa también producen ese conflicto.
- Un activo de otra versión produce `409 ACTIVO_INCOMPATIBLE`: resolverlo explícitamente antes de cambiar de catálogo, sin descartarlo automáticamente.
- Versión inexistente o total no divisible por tres produce `409 CATALOGO_INCOMPATIBLE`. UUID/parametrización HTTP inválidos: `400`.

Esto permite proyectar la demo de tres sobre una ampliación que conserve íntegros sus IDs, sin decidir silenciosamente una migración parcial de contenido. El catálogo de 150 y su activación siguen pendientes.

## Verificación ejecutada

| Comprobación | Resultado |
|---|---|
| `mvn -B -ntp -Pintegration verify` | 66 pruebas locales y 50 integraciones, 0 fallos/errores/omitidas; XML inspeccionados. |
| Recorridos sobre fixture sintético de 150 | 50 POST normales y sus 150 cierres por HTTP; 150 IDs distintos, orden persistido, mapa de 50 nodos y repaso separado. No valida contenido editorial. |
| Inicio/descarte frente a GET concurrentes | Lecturas coherentes, sin selecciones parciales ni altas por consultar. |
| Orden V9 | Relleno sobre tablas clonadas de prueba, independencia por aprendiz, unicidad y normales posteriores con reloj anterior. |
| Android existente contra Spring V9 aislado | 14 instrumentadas aprobadas; recorrido, cierre incierto, repaso, descarte y reapertura siguen funcionando. No prueba la futura UI del mapa. |
| Compilación/lint Android | Debug y APK de instrumentación correctos; lint 0 errores/24 advertencias. JVM sin cambios, tarea reutilizada: último informe 162 pruebas aprobadas. |

Backend construido en copia temporal para no reemplazar el JAR abierto de la demo. MySQL 8.4.13 y esquema `espalearn_test` en contenedores independientes. Instrumentación sólo en AVD `EspaLearn_F4_Verificacion`, `emulator-5556`, Spring loopback 8082, Groq deshabilitado. La pasada final usó datos limpios del AVD de pruebas, no del emulador personal.

Incidencias retenidas: una pasada detectó que el test de descarte esperaba la aparición del botón antes de su habilitación; se corrigió la espera del test, no el bloqueo de producción. Otra pasada tuvo timeouts de conexión emulador→PC; su causa no se localizó. La suite final de 14 pasó en el AVD de pruebas limpio, sin aumentar timeouts HTTP ni modificar permisos/configuración de red de la app.

Informes, logs de intentos y JAR de prueba en `%LOCALAPPDATA%/EspaLearn/pruebas-mapa-backend/`. Los resultados de backend no equivalen a cobertura de lógica móvil.

## Ensayo de actualización sobre clon de la demo

Se tomó un respaldo de sólo lectura de la base principal V8 y se importó en un MySQL temporal, sin instrucciones de cambio de base. El JAR nuevo aplicó **Flyway V8 → V9 sobre ese clon**, con Groq apagado.

- Nueve tablas de datos previas conservaron sus columnas/valores originales; también los registros Flyway anteriores.
- Once lecturas HTTP existentes (catálogo, progreso, activo, recorridos y feedback) fueron iguales entre la demo y el clon migrado.
- El nuevo GET de mapa del clon devolvió 200 con un nodo real de la demo.
- La base original se volvió a comprobar en V8, con lecturas conservadas. No se le aplicó V9 ni se reinició Spring/MySQL/Android.

Respaldo: `%LOCALAPPDATA%/EspaLearn/respaldos/espalearn-clon-antes-V9-20261126-114811.sql`. Informe: `pruebas-mapa-backend/clon-v8-v9-resultado.json`. El clon y su Spring 8083 se retiraron al terminar. No hubo POST/PUT/DELETE ni generación Groq en este ensayo.

## Continuación Android y siguiente operación

DTO/modelos/repositorio y pantalla Compose aprobada ya están integrados y verificados: [mapa Android](mapa-android.md). Se representan los nodos reales, sin dibujar 50 ficticios sobre la demo de tres. La actualización coordinada ya se ejecutó con autorización y respaldo fresco: demo V9/JAR y APK compatibles, datos y lecturas conservados. El endpoint y el mapa de un nodo real están disponibles en la demo. Siguiente paso: prueba manual de Felipe, sin confundirla con las verificaciones automatizadas.

[Maqueta aprobada visualmente](maquetas/README.md) · [Propuesta](propuesta-mapa-recorridos.md) · [Piloto de contenido pendiente de ampliación](f5-catalogo-piloto.md).
