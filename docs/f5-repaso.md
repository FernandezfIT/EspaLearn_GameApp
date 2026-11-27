# F5 — repaso voluntario de la vertical de tres palabras

Corte: 26/11/2026. Primer bloque de F5 implementado y probado; no representa el catálogo de 150 entradas ni la cobertura de lógica medida. Felipe confirmó posteriormente que la prueba manual indicada funciona; no se atribuyen pasos adicionales no descritos. Continuación: [piloto editorial de diez fichas](f5-catalogo-piloto.md), aún no activado en MySQL.

## Comportamiento

- Al completar el catálogo, Inicio y Resumen ofrecen **Comenzar repaso**. Consultar o actualizar no lo inicia automáticamente.
- El servidor selecciona y persiste tres palabras de la versión solicitada y conserva ese lote y orden durante Descubrir, Con apoyo y Menos apoyo. En esta demo son pan, manzana y pera.
- El recorrido es de tipo `REPASO`, con identidad propia. No reabre ni borra el recorrido normal completado.
- La cobertura se deriva sólo de palabras de recorridos `NORMAL` completados y se limita a los IDs editoriales de la versión consultada. El logro depende de haber completado un recorrido normal; el repaso no concede otro ni cambia la preferencia del marco.
- Volver conserva el repaso activo; **Retomar repaso** vuelve a la etapa pendiente. Un repaso nuevo necesita otra acción explícita. Sólo se puede descartar uno incompleto, con confirmación; se conservan cobertura e historial normal.

## Backend

Se reutiliza `POST /api/v1/aprendices/{aprendizId}/recorridos` con `tipo: "REPASO"`, `solicitudId` y `versionCatalogo`.

Sin activo compatible, `REPASO` requiere que no queden palabras pendientes en esa versión. Antes de ese punto devuelve `409 REPASO_NO_DISPONIBLE`. Versión inexistente devuelve `409 CATALOGO_INCOMPATIBLE`; un catálogo con menos de tres elegibles devuelve `409 PALABRAS_INSUFICIENTES`. Un activo de otro tipo o versión conserva `409 ACTIVO_INCOMPATIBLE`.

Se conservan el bloqueo por aprendiz, solicitud idempotente, selección única, cierres secuenciales y consultas/reconciliación de F4. El repaso usa los mismos endpoints de cierre, feedback y descarte; no necesita una migración SQL nueva sobre V8.

## Android

`VerticalRepository.preparar(tipo)` permite iniciar el repaso explícito y recuperar cualquier recorrido activo sin convertir su tipo. DataStore conserva atómicamente la clave y el tipo de un inicio pendiente. Las claves anteriores sin tipo se interpretan como `NORMAL`. Una petición incierta no se reutiliza como otro tipo.

La validación de inicio y cierre comprueba también el tipo. La sesión y el panel muestran **Repaso · …**; Inicio/Resumen distinguen el modo y aclaran que no suma palabras ni otro logro. Se conserva Retrofit → Spring, Room para las cartas y DataStore para perfil/preferencias; no hay cola offline.

## Verificación ejecutada

| Comprobación | Resultado |
|---|---|
| Android `:app:testDebugUnitTest` | 160 pruebas, 0 fallos/errores/omitidas; XML inspeccionados. |
| Android `:app:assembleDebug :app:assembleDebugAndroidTest` | Compilación correcta. |
| Android `:app:lintDebug` | 0 errores y 22 advertencias. |
| Backend `mvn -B -ntp -Pintegration verify` | 45 pruebas locales y 38 integraciones, 0 fallos/errores/omitidas; XML inspeccionados. |
| Instrumentación opt-in contra Spring/MySQL | 12 casos aprobados, incluidos los cuatro de `VerticalRealTest`. |

Backend compilado en copia temporal para no reemplazar el JAR abierto de la demo. MySQL 8.4.13 temporal en contenedor independiente, base `espalearn_test`, puerto loopback asignado dinámicamente. Spring de instrumentación en `127.0.0.1:8082`, Groq deshabilitado. Emulador aislado `EspaLearn_F4_Verificacion`, `emulator-5556`, sin cargar/guardar snapshot; almacenes e identidades propios de cada prueba.

El caso nuevo recorre las tres etapas normales desde UI, inicia voluntariamente repaso, confirma Descubrir, vuelve desde Con apoyo y recupera el mismo repaso, termina las dos etapas restantes, comprueba cobertura/marco/perfil e historia normal, y comienza/descarta otro repaso. Las pruebas backend cubren además concurrencia/idempotencia, rechazo prematuro, cierre repetido y cobertura por versión. Las unitarias Android cubren inicio de repaso incierto, recuperación con otro repositorio, clave antigua y rechazo de tipo inesperado.

Los informes de esta ejecución y el JAR aislado quedaron localmente en `%LOCALAPPDATA%/EspaLearn/pruebas-f5/`. No se versionan artefactos ni credenciales. Para reproducir la instrumentación usar exclusivamente un emulador y backend de pruebas y los argumentos `runBackendTests=true` y `backendTestUrl`; no apuntar a la base de demo.

## Demo del usuario preparada — 26/11/2026

Con autorización posterior de Felipe se actualizó Spring en `127.0.0.1:8080` al JAR F5 verificado y se instaló la APK debug con `adb install -r` en `emulator-5554`, sin desinstalar ni limpiar datos. Se verificó previamente que los certificados de la APK instalada y la nueva coinciden. MySQL no se reinició.

Respaldo SQL, APK anterior y archivos privados de la app en `%LOCALAPPDATA%/EspaLearn/respaldos/antes-F5-20261126-103043/`. La comparación de los datos SQL antes/después fue idéntica; también las lecturas de catálogo, progreso, recorrido completado y feedback. Las preferencias del perfil fueron idénticas byte a byte tras instalar y antes de abrir la app. Se abrió Inicio y se inspeccionó captura/jerarquía: perfil y marco presentes, progreso **3 de 3**, etapas normales confirmadas y botón **Comenzar repaso** visible y habilitado. El asistente no lo pulsó ni creó otro recorrido.

Groq sigue apagado. El servidor quedó ejecutándose; ruta del JAR, PID, log y huellas se conservan localmente en `%LOCALAPPDATA%/EspaLearn/pruebas-f5/demo-f5-lista.json`. Pendiente la prueba manual de Felipe: iniciar repaso, completar Descubrir, retomar Con apoyo y terminar sin aumentar 3/3. La preparación de esta pantalla no acredita aún esa prueba manual.

## Límites y siguiente paso

- En la verificación aislada inicial no se había actualizado la demo; ese límite operativo queda superado por la preparación autorizada descrita arriba. No se borraron el perfil, historial normal ni frase guardada.
- No hubo llamadas a Groq real, commit/push, firma ni despliegue. Las pruebas usaron alternativa local y los dobles existentes; no acreditan llegada de una frase real al panel de un cierre nuevo.
- Continúa F5: revisar un lote editorial de diez antes de ampliar a 150 sustantivos, imágenes/mappings/créditos y medición explícita de cobertura de lógica móvil. No confundir 160 pruebas con un porcentaje de cobertura.
