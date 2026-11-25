# F4 — descarte de un recorrido incompleto

## Backend

`DELETE /api/v1/aprendices/{aprendizId}/recorridos/{recorridoId}`:

| Resultado | Significado |
|---|---|
| `204` | Se descartó el recorrido activo de este aprendiz y se liberaron sus palabras. |
| `409 RECORRIDO_COMPLETADO` | El recorrido ya terminó y no se modifica. |
| `404 RECORRIDO_NO_ENCONTRADO` | Ese recorrido no está disponible para la identidad indicada, también después de descartarlo. No permite distinguir un ID ajeno de uno ausente. |

La operación se serializa con el inicio, el cierre y las escrituras de feedback para este aprendiz. En una transacción se borran feedback, cierres, etapas, selección y recorrido; no se borran el aprendiz, su perfil local, otros recorridos ni el presupuesto ya consumido. Una respuesta tardía de Groq no puede volver a guardar el feedback de un cierre eliminado.

La migración V8 conserva las claves de las solicitudes de inicio, pero elimina su referencia al recorrido al descartarlo. Si se repite una de esas solicitudes, el POST devuelve `409 SOLICITUD_DESCARTADA`; empezar intencionalmente otro recorrido requiere una solicitud nueva.

## Verificación y frontera

`mvn -Pintegration verify` en una copia de compilación aislada contra MySQL 8.4.13 de prueba: 44 pruebas locales y 33 de integración aprobadas. Los casos nuevos cubren borrado y liberación del lote, reintento de inicio, recorridos ajenos y completados, y respuesta tardía con un proveedor simulado. Esas pruebas no usaron la base del emulador.

## Android

En Inicio, **Descartar recorrido** aparece sólo para el activo. **Cancelar** o volver desde la sesión no envían DELETE. Con `204`, Android quita la referencia de ese ID. Ante un timeout, `404`, `409` o error de servidor que deje duda, no repite DELETE automáticamente: consulta con GET el mismo ID. Si lo encuentra, lo conserva; si recibe el `404 RECORRIDO_NO_ENCONTRADO` del backend, limpia sólo la referencia coincidente. Si no puede verificarlo, conserva el estado y pide actualizar. El perfil, la identidad, el marco y la caché de cartas no se borran.

Pasaron 144 unitarias Android y 10 instrumentadas en un emulador aislado con Spring V8 y MySQL 8.4.13. La prueba recorre una etapa, vuelve y cancela sin borrar, confirma el descarte y comienza otro recorrido. La compilación debug pasó y lint dio 0 errores y 22 advertencias.

Después se respaldó la base de demo, se reinició Spring con Groq apagado y se confirmó V8. Las lecturas de recorrido completado, progreso, catálogo y frase de IA fueron idénticas antes y después. El catálogo demo ya está agotado; el repaso sigue en F5. No se reinstaló la aplicación.

## Recuperar un inicio o cierre incierto

- **Inicio:** `GET /api/v1/aprendices/{aprendizId}/recorridos/solicitudes-inicio/{solicitudId}` consulta la clave original. Si ese inicio se confirmó, Android recupera el mismo recorrido sin otro POST. `404 INICIO_NO_REGISTRADO` deja la misma clave para un reintento explícito; `409 SOLICITUD_DESCARTADA` la retira sin crear otro recorrido automáticamente.
- **Cierre:** `GET /api/v1/aprendices/{aprendizId}/recorridos/{recorridoId}/etapas/{etapaId}` devuelve el cierre registrado y el estado del recorrido. Tras perder la respuesta del PUT, Android verifica solicitud, etapa, versión y resultados completos. Si no coincide, no se atribuye ese cierre; si no existe, se puede reintentar con el mismo cuerpo en la sesión. No es una cola offline: al reabrir la app se recupera la etapa pendiente del servidor.

Verificación posterior: 151 unitarias Android, 11 instrumentadas, 44 pruebas locales y 35 integraciones del backend con MySQL aislado. La prueba instrumentada descartó en Android las respuestas de POST y PUT **después** de ejecutarse realmente contra Spring/MySQL y comprobó la recuperación sin repetir escrituras. Los casos sin commit y las respuestas distintas se probaron con dobles. Sin cambiar el servidor o la APK del usuario en este corte.
