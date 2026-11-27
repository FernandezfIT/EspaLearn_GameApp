# F3 — feedback opcional de vocabulario

> **27/11/2026: panel real confirmado.** [Prueba manual autorizada](f3-panel-groq-real.md): Felipe cerróDescubrirdesdeAndroid, vio«FrasegeneradaconIA», captura inspeccionada yGROQpersistido/GETsinregenerar. Unintento259tokensinternos, GroqrestauradoOFF. Los resultados yla frase«falta comprobar» delcorte inicial abajo son históricos. No se repite generación ni se habilita por defecto.

## Qué hace el backend

El `PUT` que confirma la etapa de F2 no llama a Groq. Después del cierre, el recurso `/api/v1/aprendices/{aprendizId}/recorridos/{recorridoId}/etapas/{etapaId}/feedback` permite:

- `GET`: leer el mensaje guardado o la alternativa editorial, sin crear una reserva ni generar texto.
- `POST`: reservar una vez por cierre y versión del prompt, o reutilizar el mensaje existente. Requiere un cierre confirmado del mismo recorrido. La generación no mantiene abierta la transacción del cierre ni la de feedback.

La respuesta identifica `estado` (`SIN_GENERAR`, `GENERANDO` o `DISPONIBLE`), `origen` (`LOCAL` o `GROQ`), `texto` y `versionPrompt`. El texto local se puede mostrar mientras otra petición genera. Si la generación falla, vence, no hay permiso interno o su respuesta no sirve, se conserva la alternativa sin reintentar ni cambiar el avance. Si Groq está desactivado, un `POST` devuelve la alternativa sin tomar la reserva.

## Qué muestra Android

Tras confirmar el cierre, la sesión muestra un mensaje local con **Continuar** disponible. El POST de feedback va aparte: un texto recibido a tiempo reemplaza el local con su etiqueta de origen (`Refuerzo local` o `Frase generada con IA`). La petición puede seguir en segundo plano al salir de esa pantalla mientras viva el ViewModel del recorrido. Resumen consulta con GET el mensaje de la última etapa confirmada; refrescarlo no solicita otra frase. Si el fallo es del cierre, no se muestra el panel ni se solicita feedback.

## Activación y límites de la demo

Groq está **apagado por defecto**. Para la prueba manual posterior, `GROQ_ENABLED=true` y `GROQ_API_KEY` se configuran únicamente en el entorno del **proceso Spring**, no en Android. No guardar la clave en Git, pegarla en el chat ni incluirla en capturas o logs. Si se solicita activar pero falta una clave válida para construir el cliente, se conserva el modo local. La integración no modifica la cuenta de Groq ni cambia el plan: comprobar Free antes de habilitarla. Usar sólo el entorno demo controlado con datos ficticios; el UUID no sustituye autenticación. No exponer este backend en Internet.

| Variable (opcional) | Predeterminado | Qué controla |
|---|---|---|
| `GROQ_MODEL` | `openai/gpt-oss-20b` | Modelo para redactar una frase, esfuerzo `low`. |
| `GROQ_MAX_COMPLETION_TOKENS` | `256` | Tope de generación, no incluye el prompt. |
| `GROQ_TIMEOUT_MS` | `4000` | Espera de la respuesta HTTP completa. |
| `GROQ_DAILY_REQUESTS` | `12` | Intentos por día UTC, sin devolver intentos fallidos. |
| `GROQ_DAILY_TOKENS` | `4096` | Presupuesto interno para admitir nuevas llamadas. |
| `GROQ_RESERVE_TOKENS` | `512` | Estimación que se reserva antes de cada llamada. |

La reserva exige margen de solicitudes **y** de tokens. Si la respuesta contiene un `usage.total_tokens` válido, se ajusta el cargo del día original; si el uso es desconocido, se mantiene la reserva. Si el uso supera la estimación, se contabiliza igual: el total podría pasar de 4.096 y el backend dejaría de admitir intentos ese día. El saldo local se guarda en MySQL y no equivale a la cuota, facturación o ventana de Groq.

Se permite una generación simultánea **por instancia**. Tras HTTP `429`, esa instancia pausa nuevas llamadas según `Retry-After` (60 segundos si falta o es inválido). La espera no se aplica al jugador: recibe la alternativa. El adaptador no ejecuta reintentos automáticos.

## Pruebas del corte

Desde `backend/recorridos`, `mvn test` ejecuta la suite local. Con la base aislada `espalearn_test` según [F1](f1-backend.md), `mvn -Pintegration verify` comprueba reservas concurrentes, saldo persistido, reutilización y fallos. Los tests no usan Groq real. En Android, `:app:testDebugUnitTest`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest` y `:app:lintDebug` pasan (135 unitarias; lint: 0 errores, 22 advertencias). La suite instrumentada (9 pruebas, con `runBackendTests=true`) recorrió las tres etapas y Resumen en un emulador con Spring y MySQL temporal, con Groq apagado. Antes de dar F3 por cerrado falta comprobar que una frase de Groq se vea en el panel con el proveedor real.
