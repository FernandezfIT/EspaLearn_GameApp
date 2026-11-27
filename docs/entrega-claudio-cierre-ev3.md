# Entrega a Claudio — tres tareas finales EV3

**Fecha:** 27/11/2026. **Destinatarios:** Claudio Novoa y su agente de programación (Claude u otro). **Este documento da instrucciones: las tres tareas todavía NO están implementadas por esta entrega.**

## 0. Encargo y decisiones confirmadas por Felipe

Implementar únicamente, en este orden:

1. **Bienvenida sencilla con el nombre/identidad de EspaLearn y un botón «Entrar».** No un menú nuevo y no un splash cronometrado que desaparece solo.
2. Sustituir la entrada numérica de edad por **selección de fecha de nacimiento**, calcular edad y conservar el rango **7–10 años inclusive**. Felipe lo confirmó expresamente; no cambiar a7–9 por interpretar antecedentes antiguos.
3. Preparar y comprobar una **APK release firmada funcional para la demostración LAN**, sin perder lo que ya funciona ni incluir secretos.

No rehacer la aplicación ni “modernizar” el proyecto como parte de este encargo. Si aparece una necesidad fuera de estas tres tareas, explicarla y pedir aprobación antes de implementarla.

### Lectura inicial, en orden

- [README principal](../README.md): único instructivo general de despliegue/uso.
- Este documento completo.
- [Iniciador del PC](iniciador-local.md) y [operatividad física](operatividad-lan-telefono.md).
- Contratos relevantes sólo cuando haga falta: [EV3](contratos-ev3-f0.md), [mapa](contrato-mapa-v1.md), [F4](f4-descarte.md), [feedback](f3-feedback-groq.md).

Los documentos EV2 y el README archivado son **históricos**, no una orden de volver al catálogo de cuatro palabras ni al inicio anterior.

## 1. Punto de partida y recepción

- Repositorio: `FernandezfIT/EspaLearn_GameApp`.
- Rama de origen de la entrega: **`feature/f3-groq-feedback`**, con los cambios LAN/iniciador/documentación incluidos.
- El último corte publicado ANTES de esos cambios era `bdb8d7266116d2f1f8832ab7153d57f7e562ba66`. **Ese SHA por sí solo NO contiene el iniciador ni esta entrega.** Al recibir, registrar el SHA que Felipe efectivamente publique con este documento. No inventarlo ni asumir que `develop`, `main` o `feature/logica-datos` son la base correcta.
- Verificar `git status --short --branch` y `git log -1 --oneline`. Si hay cambios ajenos sin guardar, no descartarlos ni hacer `reset --hard`/`clean`/restauraciones masivas. Acordar una rama de trabajo de Claudio desde el corte recibido.
- Deben existir `scripts/iniciar_espalearn.py`, `app/src/demoLocal/res/xml/network_security_config.xml` y este archivo. Si faltan, detenerse: es la copia equivocada.
- Git no trae `.env`, bases de datos, contraseñas, keystores ni datos del teléfono de Felipe. En otra PC seguir el README y usar datos ficticios; no afirmar que se migró su historial.

### Ya está funcionando: no es trabajo pendiente

- Android Compose/MVVM, perfil/cámara/avatar/marco y persistencia local.
- Backend Spring/MySQL, catálogo **`catalogo-150-v1` / V11**, 150 palabras/50 bloques, tres etapas y repaso separado al completar el catálogo.
- Teléfono físico con IP del PC configurable: **Opciones → Servidor local**; no depende del USB para jugar.
- Primer recorrido físico completo confirmado:3/150 palabras y1/50 bloques; reapertura del mapa comprobada después del cambio de servidor. Eso es evidencia de ese aprendiz, no progreso para precargar en otra instalación.
- Iniciador del PC con modo **1 sin Groq /2 con Groq**, clave oculta sólo en entorno del servidor y límites persistentes. El modo actual de la demo de Felipe es **OFF**; el refuerzo local es correcto en ese modo.
- Traspaso al iniciador realizado con respaldo, doce lecturasHTTP y datosSQL antes/después idénticos; MySQL no se reinició. No hace falta “reparar” la base para estas tareas.

**Comprobar estado real antes de intervenir. Nunca reutilizar PIDs, IPs o recorridos de notas viejas como si fueran actuales.**

## 2. Límites obligatorios para el agente

1. **No perder datos:** no desinstalar la app, `pm clear`, borrar DataStore/Room/avatares, limpiar userdata, descartar recorridos, recrear MySQL, ejecutar `down -v` o restaurar respaldos antiguos para conseguir que una prueba pase.
2. **No tocar backend, migraciones V10/V11, snapshots publicados, catálogo, sorteo, orden del mapa, etapas o feedback para estas tres tareas.** No agregar otra versión del catálogo ni volver a integrar fichas: ya son150. No cambiar el nombre/versión de una migración aplicada.
3. Backend sigue siendo la autoridad del avance. Tres palabras se sortean al iniciar cada recorrido y permanecen durante sus tres etapas; futuros sin asignación. Historial sólo consulta; repaso no suma cobertura ni nodo51 ni otro logro.
4. Conservar deduplicación, recuperación de inicios/cierres inciertos y descartes de F4. Un botón de bienvenida o guardar perfil NO debe iniciar/cerrar/descartar recorridos ni solicitar IA.
5. **No activar Groq ni hacer llamadas reales por iniciativa.** La autorización de una prueba real anterior ya se consumió. ElegirON, introducir clave y autorizar uso corresponde al operador en el PC. No resetear presupuestos ni trasladar ese control a Android.
6. No incluir claves/credenciales en APK, Git, README, argumentos, capturas o registros. No pedir contraseñas por chat. No publicar keystores. Sin recursos AWS/Azure, créditos o despliegue cloud: sólo arquitectura futura.
7. No abrir MySQL o Spring a toda la LAN/Internet ni permitir HTTP global. No cambiar a `0.0.0.0`, desactivar firewall o reemplazar la URL configurable por una IP personal fija.
8. Mantener paquete **`com.example.espalearn`**, contenedor compartido por proceso, instancias únicas de DataStore y Room, callbacks de cámara/FileProvider e identidad EV3. No agregar cuentas/login/backend nuevo, Firebase, Hilt/Koin, otro sistema de navegación o dependencias de calendario innecesarias.
9. No actualizar AGP/Kotlin/Gradle/SDK ni rediseñar el mapa. Ya se corrigió contraste en modo oscuro: no volver a textos de poco contraste sobre sus fondos claros.
10. No continuar el proyecto de elevar cobertura al80% por iniciativa. Añadir/comprobar las regresiones necesarias de estas tareas, sin perseguir porcentajes ni redefinir exclusiones. Los porcentajes históricos no acreditan esta versión nueva ni80% sólo unitarias.
11. Si una corrección extra parece conveniente: anotarla como hallazgo, no mezclarla silenciosamente. No hacer merge/push/tag/publicarAPK sin autorización de Claudio/Felipe.

## 3. Tarea 1 — bienvenida estable con «Entrar»

### Comportamiento obligatorio

Al abrir una instancia nueva de la app, mostrar una pantalla sencilla de bienvenida **antes del mapa y antes de pedir configurar servidor o crear perfil**. Debe contener nombre/identidad de la app y un botón principal **«Entrar»**. Usar recursos existentes/estilo actual; no descargar imágenes, usar fotos personales ni crear un menú de funcionalidades no solicitado.

- No avance automático, temporizador, `delay`/`sleep` decorativo ni sustitución por una pantalla de carga.
- «Entrar» continúa al flujo que ya existe:
  - varianteLAN sin IP guardada → Servidor local → perfil si falta → mapa;
  - varianteLAN con IP y perfil → mapa;
  - IP guardada sin perfil → creación de perfil;
  - debug de emulador → su flujo actual, conservando `10.0.2.2:8080`.
- La bienvenida no necesita servidor, perfil ni Internet para dibujarse. No debe hacerPOSTs ni iniciar un recorrido al pulsar «Entrar».
- Pulsaciones repetidas no apilan destinos ni duplican contenedores/ViewModels/peticiones de escritura.
- Rotación/recreación, vuelta de cámara, ajustes o reanudación de una sesión no deben obligar a pasar de nuevo por «Entrar» ni interponerla durante una operación pendiente.
- Es una bienvenida de entrada por nueva instancia/tarea, **no un onboarding persistido que aparece sólo después de instalar**. Conservar estado por recreación de Activity, no guardar permanentemente “ya vio bienvenida” en el perfil.
- Atrás en bienvenida puede cerrar como una pantalla inicial normal. Dentro del mapa/perfil/sesión conservar las reglas vigentes; no resetear su navegación para forzar la bienvenida.

### Puntos concretos

Base de rutas Kotlin: `app/src/main/java/com/example/espalearn/`.

| Archivo | Qué revisar/hacer |
|---|---|
| `MainActivity.kt` | Actualmente monta directamente `ConexionLocalRoute`/`AppNavHost`. Punto recomendado para una compuerta de bienvenida pequeña, con estado `rememberSaveable`, sin reemplazar el NavHost existente. Conservar Scaffold/insets/tema. |
| Nuevo `ui/screens/bienvenida/BienvenidaScreen.kt` | Composable de presentación y callback `onEntrar`, sin repositorio ni red. El nombre puede adaptarse, no la función solicitada. |
| `navigation/AppNavHost.kt` | `AppDestination.INICIO` actualmente representa el mapaEV3. No confundir ese nombre con una bienvenida ya implementada. No hace falta reescribir sus destinos; preservar retorno de perfil, sesión, resumen y configuración. |
| `ui/screens/conexion/ConexionLocalRoute.kt` | Mantenerlo después de la bienvenida y conservar lectura/error/reintento deIP. No saltarlo para aparentar una entrada más rápida. |

`ui/screens/inicio/InicioScreen.kt` y `navigation/InicioRoute.kt` pertenecen al flujo inicial/legado: **no reutilizar su mapa de etapas para sustituir el mapaEV3**. Cualquier reutilización debe limitarse a presentación compatible, no lógica antigua.

## 4. Tarea 2 — fecha de nacimiento y edad calculada

### Contrato de datos y cálculo

La fecha usada en la demo debe ser **ficticia**. Actualizar el texto del formulario a “nick y fecha de nacimiento ficticios”; no pedir datos reales de menores ni enviar esta fecha a Spring/Groq.

- Reemplazar el cuadro numérico por selector de fecha, usando Material3/Android ya disponible. Mostrar fecha seleccionada y **edad calculada de sólo lectura**; no mantener una segunda entrada editable de edad.
- Fuente de verdad: **fecha civil `LocalDate`**, no año suelto ni timestamp. Persistir ISO `yyyy-MM-dd`; mostrarla en formato legible/localizado.
- Calcular años cumplidos con `Period.between(fechaNacimiento, hoy).years` o equivalente comprobado. No usar `añoActual-añoNacimiento`, división por365 o diferencias de milisegundos.
- `hoy` debe ser inyectable en la lógica para pruebas, usando una política consistente de fecha local del dispositivo. Recalcular al abrir/guardar perfil; no dejar un entero derivado como edad eterna. No persistir sólo el resultado de edad.
- Rango de guardado: **7 ≤ edad ≤10**. Rechazar fecha ausente, inválida o futura. El máximo permitido incluye hasta el día anterior al11.º cumpleaños.
- Para29/02, usar y probar la misma política de `Period.between`: en año no bisiesto cumple el nuevo año el1/03. Es una regla técnica del perfil ficticio, no una declaración legal de mayoría de edad.
- Si el selector Material3 devuelve `selectedDateMillis` referido aUTC, convertirlo a `LocalDate` usando **UTC**, no la zona chilena/local: evitar guardar el día anterior. La comparación con “hoy” usa la política local elegida; no mezclar selecciónUTC con fecha civil almacenada como instante.
- Cancelar el diálogo no cambia la fecha previamente aceptada en el borrador; confirmar sí. Una selección inválida no se persiste. No asignar por defecto una fecha completa como si el usuario la hubiese elegido.
- Mantener errores por campo y el comportamiento actual: al primerGuardar se activa validación, luego se actualiza al corregir; no confundir error de campo, cámara yE/S. Bloquear duplicados/salida durante guardado como ahora. Éxito sólo después de escritura confirmada.

### Migración no destructiva de perfiles actuales

Hoy existe `Perfil(nick, edad: Int, avatar)` y **no existe fecha almacenada**. No se puede deducir día/mes a partir de edad.

1. Ampliar el modelo con fecha nullable para compatibilidad (por ejemplo `fechaNacimiento: LocalDate? = null`, añadido al final). Mantener inicialmente el entero `edad` como compatibilidad/valor derivado; cuando hay fecha válida, la edad utilizada debe calcularse desde ella. No mantener dos fuentes independientes que se contradigan.
2. Agregar una clave de fecha ISO al MISMO DataStore `espalearn_preferencias`. No cambiar nombre/archivo ni crear otro perfil/UUID. Puede versionarse el esquema a2 con lector compatible con1y2; no requerir la nueva clave para leer un perfil antiguo.
3. Perfil antiguo sin fecha: sigue siendo un perfil válido para abrir mapa/sesión; conservar nick, edad anterior, avatar, marco, progreso y toda referenciaEV3. Mostrar “Fecha no registrada” en edición. **No inventar 1deenero, hoy-menos-edad ni una fecha de respaldo.**
4. Al editar un perfil antiguo, pedir selección explícita de fecha antes de confirmar ese guardado; cancelar conserva íntegro el perfil anterior. No forzar edición al arrancar ni bloquear el mapa por tratarse de un perfil legado.
5. Cuando el usuario guarda por primera vez una fecha válida, persistir fecha+edadcalculada+resto del perfil de forma coherente, junto con el progreso que ya existía. Cambiar edad no cambia identidad, nivel, cobertura ni recorridos.
6. Si una fecha válida almacenada envejece fuera del rango, **no borrar ni convertir el perfil en ausente al leer**. Mantener acceso/historial y pedir corregir una fecha ficticia admisible al guardar una edición. La restricción7–10 se aplica a confirmación del formulario, no como mecanismo de borrado automático.
7. Fecha persistida malformada o error de lectura debe ser error recuperable, nunca perfil nuevo/vacío ni borrado silencioso. No dejar una `DateTimeParseException` sin manejar que tumbe la UI. Mantener la distinción `ErrorLectura`/ausencia real de perfil.
8. Adaptar `SavedStateHandle`: conservar la fecha civil comoStringISO/primitiva, no guardar objetos de UI/contextos. Borradores antiguos con sólo `perfil.edad` no permiten inventar fecha. Preservar nick, candidata de avatar, modo y validación. Una escritura interrumpida sigue siendo interrumpida, no éxito.
9. Probar que cambiar avatar, marco o progreso después de migrar **no elimina la fecha**: el almacén también se escribe desde esas rutas. No reemplazar el perfil por un constructor viejo que omita el campo nuevo.

No se necesita migraciónSQL/backend para esto. El perfil sigue local. No tocar `PreferenciasEv3` ni `espalearn_conexion_local` para cambiar la edad.

### Archivos implicados

Relativos a la base Kotlin anterior, salvo la fila de previews que indica su ruta desde la raíz del repositorio:

| Archivo | Responsabilidad |
|---|---|
| `model/Perfil.kt` | Fecha opcional compatible, contrato del perfil confirmado. |
| `model/state/PerfilUiState.kt` | Borrador de fecha y errores; retirar dependencia de entrada libre `edadTexto` en la UI nueva. |
| `domain/PerfilValidator.kt` | Conservar validaciónNickNFC/letrasUnicode/dígitosASCII/3–20/sinrecortar. Añadir validación desde fecha/cálculo con hoy inyectable. No cambiar `EDAD_MIN=7`, `EDAD_MAX=10`. Puede extraerse un helper pequeño, no una arquitectura nueva. |
| `viewmodel/PerfilViewModel.kt` | Selección, validación, guardar, restaurar borrador y errores. Actualmente usa `editarEdad`, `edadConfirmada` y `perfil.edad` como texto: reemplazar ese camino de edición, no sólo la etiqueta visual. |
| `repository/AppPreferencesStore.kt` | Leer/escribir claveISO y compatibilidad de esquema. Hoy usa `perfil_nick`, `perfil_edad`, `avatar_*`, `version_esquema=1`; no limpiar las demás claves. |
| `repository/LocalAppRepository.kt` | Conservación de perfil/progreso y propagación de fallos; revisar copia de perfil al guardar avatar/etapas/marco. No perder nueva fecha en escrituras posteriores. |
| `repository/PerfilProgresoStore.kt`, `AppRepository.kt` | Revisar compatibilidad de contratos/fakes; no generar un segundo repositorio. |
| `ui/screens/perfil/PerfilScreen.kt` | Selector, fecha y edadreadonly, errores, bloqueo y textos ficticios. Conservar cámara/avatar y botónGuardar. |
| `navigation/AppNavHost.kt`, `viewmodel/ViewModelFactories.kt` | Conectar nueva firma/callback/reloj si se inyecta; conservar la keyestable`perfil`, `guardadoConsumido` y navegación sólo tras éxito. |
| `app/src/debug/java/com/example/espalearn/preview/PerfilScreenPreview.kt`, `NavegacionDemo.kt` | Adaptar previews/fakes a la nueva firma. No deshabilitarlos para esconder errores de compilación ni convertirlos en entrada real. |

## 5. Tarea 3 — APK firmada que realmente funciona por LAN

### Trampa del estado actual

En `app/build.gradle.kts`:

| Variante actual | Uso |
|---|---|
| `debug` | Emulador: `http://10.0.2.2:8080/`, `DEMO_LOCAL=false`. |
| `demoLocal` | TeléfonoLAN: `http://espalearn.test:8081/`, `DEMO_LOCAL=true`, IPeditable, **firma debug**, no releasefinal. |
| `release` | `https://example.invalid/`, `DEMO_LOCAL=false`, sin preparación de firma final. **No sirve entregar esa APK simplemente firmándola.** |

La firma no aloja Spring/MySQL ni activaGroq. Una APKdebug firmada automáticamente tampoco satisface por sí sola la entrega release.

### Implementación acotada recomendada

Crear una variante de entrega **`demoEntrega`** inicializada desde`release` (no desde`debug`):

- Mantener applicationId/namespace ySDK33/37/37. `debuggable=false`, sin `testOnly=true` ni agente/coberturaJaCoCo. No asignarle `signingConfigs.debug` ni heredar recursos de demostración sintética de `src/debug`.
- `DEMO_LOCAL=true` y URLlógica `http://espalearn.test:8081/`, conservando `ConexionLocalStore`, DataStoreseparado, DNSprivadoOkHttp y configuraciónIPv4 enapp.
- Agregar `app/src/demoEntrega/res/xml/network_security_config.xml` equivalente al de`src/demoLocal`: HTTPexclusivamente a`espalearn.test`, `includeSubdomains=false`, basecleartextfalse. No permitir todoHTTP ni confiar certificados arbitrarios. No fijar IP en código.
- Conservar comportamiento debug/emulador y demoLocal de verificación. No reemplazar el cliente real por fakes. No activar optimización/R8 ni migrar plugins como tarea adicional para “ser release”; mantener el criterio actual salvo necesidad demostrada y aprobada.
- Asignar/documentar `versionCode` y `versionName` de entrega; para actualizar una instalación del mismo certificado, versionCode debe ser mayor. **Incrementar versión NO arregla un certificado distinto.**
- Mantener manifiesto, FileProvider `${applicationId}.fileprovider`, permiso de red local cuando corresponda y manejo actual por versiónAndroid. No bajar targetSDK ni quitar permisos para evitar el flujo.

Si se propone modificar la variante`release` en lugar de crear`demoEntrega`, acordarlo primero y demostrar todos los criterios anteriores. No dejar dos variantes presentadas como “final” con configuraciones contradictorias.

### Firma y datos personales: parar antes de decidir

1. Preguntar a Claudio/Felipe si existe un keystore académico y quién custodiará clave, alias y copia segura. No asumir que el debug de otraPC comparte certificado. No generar ni compartir una clave privada sin ese acuerdo.
2. Keystore/contraseñas fuera deGit. Revisar exclusiones de `.jks`, `.keystore`, `.p12`/`.pfx` y archivosdeconfiguración de firma que se elijan. No poner secretos en el `gradle.properties` del repositorio; no confundirlo con el archivo privado del usuario.
3. Usar el asistente de firma de Android Studio (APK, móduloapp, variante`demoEntrega`) o una configuración equivalente alimentada por secretos locales/entorno. Nunca contraseñas en `-P...`, `--ks-pass pass:...`, chat o comandos registrados. No imprimir configuración de firma con valores secretos.
4. Comprobar certificado actual antes de actualizar cualquier teléfono existente. **La app personal actual de Felipe usa certificado debug compatible con su instalación, no el futurocertificado release.** Si cambia el certificado, no desinstalar/limpiar ni cambiarapplicationId para fingir migración. Probar la release en dispositivo/emulador limpio y dedicado, o acordar explícitamente una migración respaldada antes de tocar el personal.
5. La APKfirmada sí puede entregarse por el canal acordado; **el keystore y sus contraseñas nunca van enGitHub ni junto a la descarga pública**. Si el docente pide archivos de firma, confirmar canal privado y requisitos con los responsables.

### Verificación del artefacto, no sólo “BUILD SUCCESSFUL”

- Revisar APK/manifestfusionado/BuildConfig efectivos: varianteLAN, noexample.invalid activo, no10.0.2.2enfísico, `debuggable=false`, `testOnly` ausente/false, políticaHTTPacotada, SDKmínimo/objetivo y versión previstos.
- Verificar firma con `apksigner verify --verbose --print-certs <APK>` o APKAnalyzer/herramientaSDK equivalente. Verificar certificado de actualización antes de instalar; este comando de verificación no necesita contraseñas.
- CalcularSHA256 y registrar archivo, tamaño, versión, applicationId, variante, huella pública del certificado y métodos/resultados de comprobación. No adjuntar secretos ni fotos del perfil.
- Instalar en destino de pruebas explícito compatible; comprobar bienvenida → servidorconfigurable → perfilconfecha → mapa/recorrido/reapertura. En la buildfirmada, confirmar que sigue pudiendo cambiar IP sin reconstruirla.
- La IA se selecciona en el iniciadorPC y la clave permanece allí. Verificaciónfuncional base conOFF; una nueva llamadaGroqreal requiere autorización específica del operador, no es prerrequisito para firmar.
- Actualizar sólo el apartadoAPK/variante del READMEgeneral con el nombre definitivo y forma real de obtenerla. No inventar un enlaceGitHubRelease ni publicar binarios sin autorización. Detalles/evidencias en`docs/`.

## 6. Comprobaciones mínimas y aceptación

No usar los datos de Felipe como fixtures. Pruebas de dominio/ViewModel con relojfijo y almacenestemporales; UI/persistencia real en AVDdedicado. Antes de ejecutar instrumentadas, identificar destinos y asegurarse de no alcanzar el teléfono personal ni el emulador de demostración. Nunca lanzar una suite contra todos los dispositivos conectados por defecto.

### Bienvenida

- [ ] Apertura nueva con/sinperfil/IP muestra bienvenida sin servidor activo.
- [ ] No desaparece sola; «Entrar» continúa al flujo correcto, sin duplicados.
- [ ] Rotación/restauración/cámara/ajustes no pierden sesión o repiten la bienvenida en mitad del trabajo.
- [ ] No cambia sorteo, navegación de cierre/resumen, consultas históricas ni operacionesinciertas.

### Fecha y persistencia

Con `hoy=2030-06-15` comprobar como mínimo:

| Fecha | Esperado |
|---|---|
| `2023-06-15` | Cumple7: válido. |
| `2023-06-16` | Todavía6: inválido. |
| `2020-06-15` | Cumple10: válido. |
| `2019-06-16` | Aún10, víspera de11: válido. |
| `2019-06-15` | Cumple11: inválido. |
| ausente/futura | Error de campo, sin guardar. |

- [ ]29/02: cumpleañosbisiesto y transición28/02→1/03enno bisiesto, según política indicada; selecciónUTC no cambia un día al usar zona chilena.
- [ ] Crear/editar/confirmar/cancelarselector; reabrir/rotar/restaurarborrador; falloescritura conserva datosanteriores y no navega comoéxito.
- [ ] Perfilv1 sinfecha abre con identidad/avatar/marco/progreso iguales; no genera fecha; cancelar conserva todo; al guardar exige selección y conserva losotrosdatos.
- [ ] Cambiaravatar/marco/etapas después no pierde fecha. E/S o fecha persistida corrupta → errorrecuperable, nunca perfilnuevo/reset.
- [ ] Se mantiene validaciónnickNFC, caracteres y longitud, cámara/cancelación y borrador.

### Build y pruebas acotadas

Windows, desde raíz (Linux: sustituir `gradlew.bat` por `./gradlew`):

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDemoLocal :app:lintDebug :app:lintDemoLocal
.\gradlew.bat :app:testDebugUnitTest --tests "*Perfil*" --tests "*LocalAppRepositoryTest" --tests "*ConexionLocalStoreTest"
# Después de implementar la variante, con el mecanismo privado de firma acordado:
.\gradlew.bat :app:assembleDemoEntrega :app:lintDemoEntrega
```

Añadir/ejecutar explícitamente los tests nuevos de fecha/bienvenida que no entren en esos filtros. Añadir comprobación real aislada de migraciónDataStore; no sustituirla únicamente por un fake que ya devuelve unPerfilnuevo. Registrar comandos, entorno, destino, resultados y limitaciones. No se exige reabrir la campaña de cobertura ni ejecutar suitesbackend sin cambiarbackend.

No ocultar fallos con `ignoreFailures`, desactivar tests/lint, retirarcasos, borraruserdata o aumentar timeouts sin diagnóstico. No afirmar que estos comandos ya pasaron para las tareas nuevas: **debe ejecutarlos Claudio sobre su implementación**.

## 7. Orden y formato de devolución

1. Confirmar corte recibido, leer límites, revisar árbol limpio/estado real. No levantar ni parar la demo de Felipe sin coordinarlo.
2. Implementar bienvenida y comprobarla; después fecha+migración y regresiones; finalmente variante/firma/artefacto. Mantener cambios pequeños y revisables; no mezclar otros hallazgos.
3. No fusionar este trabajo automáticamente a`main`/`develop` ni sobrescribir la rama de otra persona. Acordar publicación/PR con los responsables.
4. Devolver dentro de`docs/` un informe que incluya:
   - SHA/base y archivos cambiados, con explicación por cada una de las tres tareas;
   - decisiones de bienvenida, cálculo/fecha y compatibilidad del perfil;
   - comandos ejecutados/resultados reales (distinguir JVM, UIaislada y comprobaciónmanual);
   - variante/versión/SHA256/certificadopúblico delAPK y canal de entrega, **sinmaterialprivado**;
   - fallos/hallazgos fuera de alcance y pendientes restantes, sin declararlos resueltos.

### Prompt breve para iniciar al agente

> Lee completo `docs/entrega-claudio-cierre-ev3.md` y el README principal antes de modificar código. Trabaja desde el corte recibido de `feature/f3-groq-feedback`. Implementa sólo bienvenida estable con «Entrar», fecha de nacimiento ficticia con edad7–10inclusive y migraciónsinpérdida, y APKreleaseLANfirmadasegura. No rehagas el flujoEV3, no modifiquesbackend/catálogo/migraciones/servidor/Groq, no borres datos ni uses los dispositivos personales como pruebas. Firma/credenciales/certificadoincompatible requieren acuerdo humano. Primero devuelve un plan de archivos y riesgos; después implementa en cambios acotados, ejecuta las comprobaciones necesarias y entrega un informe honesto. Si algo contradice estas reglas o requiere ampliar alcance, pregunta antes.
