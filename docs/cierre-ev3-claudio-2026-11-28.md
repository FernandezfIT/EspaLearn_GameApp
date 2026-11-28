# Informe de cierre EV3 — bienvenida, fecha de nacimiento y APK demoEntrega

## Base y rama

- **Base confirmada**: `5f92551c0160f89d1c32e00da6f6cc277cc06f24` (`origin/feature/f3-groq-feedback`, "feat: preparar demo LAN y entrega final a Claudio", 2026-11-27 12:02:00 -0300).
- **Rama de trabajo**: `feature/cierre-bienvenida-fecha-apk` (creada desde la base anterior; sin push/merge/tag).
- **Alcance**: sólo las tres tareas finales de `docs/entrega-claudio-cierre-ev3.md`. No se modificó backend, Flyway V10/V11, snapshots/catálogo publicado, draw/order/map/stages/feedback, comportamiento Groq ni la autoridad del flujo EV3.

## Commits (granulares, Opción A)

| # | Commit | Mensaje |
|---|---|---|
| 1 | `90649c1` | `feat: agregar pantalla de bienvenida con boton Entrar` |
| 2 | `92dafb4` | `feat: montar compuerta de bienvenida antes del flujo actual` |
| 3 | `3fb0ca5` | `test: cubrir bienvenida, recreacion y pulsaciones repetidas` |
| 4 | `ce11ff3` | `feat: agregar fecha de nacimiento opcional al perfil` |
| 5 | `c304ffb` | `feat: calcular edad de 7 a 10 desde fecha con reloj inyectable` |
| 6 | `1f28ac0` | `feat: persistir fecha ISO con lectura compatible del esquema anterior` |
| 7 | `52da289` | `feat: reemplazar edad numerica por selector de fecha en el formulario` |
| 8 | `a6b8f3e` | `test: cubrir limites de edad, 29 de febrero y migracion sin perdida` |
| 9 | `3c59975` | `build: crear variante demoEntrega heredada de release` |
| 10 | `e4ea44c` | `feat: acotar HTTP de demoEntrega a espalearn.test y versionar la entrega` |
| 11 | `3416829` | `docs: documentar variante demoEntrega y verificacion del APK` |
| 12 | *(este commit)* | `docs: registrar informe de cierre EV3 con comandos y resultados` |

## Tarea 1 — Bienvenida estable

### Qué se implementó
- `BienvenidaScreen` en `app/src/main/java/com/example/espalearn/ui/screens/bienvenida/BienvenidaScreen.kt`: identidad "EspaLearn", texto breve, botón `Entrar`. Sin temporizador, sin repositorio, sin red, sin perfil.
- `BienvenidaGate`: compuerta con `rememberSaveable` por instancia/tarea. No persiste en DataStore/perfil; no monta el contenido hasta pulsar `Entrar`.
- `MainActivity` monta la compuerta antes de `ConexionLocalRoute`/`AppNavHost`, preservando `demoLocal` y el flujo EV3 actual.
- Preview debug: `app/src/debug/java/com/example/espalearn/preview/BienvenidaScreenPreview.kt`.
- Test instrumentado: `app/src/androidTest/java/com/example/espalearn/BienvenidaTest.kt`.

### Decisión
- Bienvenida por instancia/tarea (no onboarding persistido), según especificación.

## Tarea 2 — Fecha de nacimiento ficticia y edad calculada

### Qué se implementó
- **Modelo**: `Perfil.fechaNacimiento: LocalDate? = null` agregado al final; `edad: Int` se conserva como compatibilidad/edad derivada al guardar.
- **Dominio**: `FechaCivil` convierte milisegundos UTC del DatePicker a `LocalDate` civil con `ZoneOffset.UTC` (evita corrimiento de día por zona local). `PerfilValidator` calcula edad con `Period.between(fechaNacimiento, hoy)` y `hoy` inyectable; rango inclusivo 7–10; fecha nula/futura/inválida rechazada. Política 29/02: la regla técnica es `Period.between` (en año no bisiesto cumple el 1 de marzo), cubierta por test.
- **Estado/VM**: `PerfilUiState` reemplaza edad de texto por `fechaNacimiento` y `edadCalculada` (solo lectura). `PerfilViewModel` recibe `hoy: () -> LocalDate = LocalDate.now()`; recalcula al abrir/seleccionar/guardar; persiste borrador con fecha ISO en `SavedStateHandle`; borrador antiguo con solo `perfil.edad` no inventa fecha.
- **Persistencia**: `AppPreferencesStore` sube esquema a v2 y agrega `perfil_fecha_nacimiento` ISO. Lectura tolerante: v1 sin fecha => perfil válido con `fechaNacimiento == null`; fecha malformada => `IOException` recuperable (nunca borrado silencioso). Escrituras de avatar/marco/etapas conservan perfil completo.
- **UI**: `PerfilScreen` usa selector Material3 DatePicker; muestra fecha seleccionada y "Edad calculada: X años" de solo lectura. Cancelar no cambia el borrador; confirmar actualiza borrador. Campo de edad numérica eliminado. Texto indica dato ficticio.
- **Navegación/previews**: `AppNavHost` y previews/debug actualizados a la nueva firma.

### Casos cubiertos
- Límite 2030-06-15: 2023-06-15 cumple 7 válida; 2023-06-16 tiene 6 rechazada; 2020-06-15 cumple 10 válida; 2019-06-16 víspera de 11 válida (10); 2019-06-15 cumple 11 rechazada.
- 29/02: 2020-02-29 vs 2028-02-28 => 7, 2028-02-29 => 8, 2029-02-28 => 8, 2029-03-01 => 9.
- Conversión UTC de DatePicker no cambia día civil (test con zona `America/Santiago`).
- Perfil legado v1 sin fecha: se lee válido, `fechaNacimiento == null`, no se inventa fecha; no puede guardar sin elegir fecha.
- Fecha malformada en DataStore: error de lectura recuperable (`IOException`), sin reset silencioso.
- Guardar avatar/marco/etapas conserva `fechaNacimiento`.

### Decisión de migración
- No destructiva. Se reutiliza el mismo DataStore/archivo y claves existentes; se agrega una clave opcional. No se crea un segundo perfil ni se borra progreso.

## Tarea 3 — Variante demoEntrega y APK

### Qué se implementó
- `app/build.gradle.kts`: `versionCode = 2`, `versionName = "1.1-demo-entrega"`. Nuevo buildType `demoEntrega` con `initWith(release)`, `matchingFallbacks += release`, `DEMO_LOCAL=true`, `API_BASE_URL=http://espalearn.test:8081/`, `signingConfig = null`, sin `versionNameSuffix`, sin cobertura de test.
- `app/src/demoEntrega/res/xml/network_security_config.xml`: base sin cleartext, excepción solo para `espalearn.test`.
- `README.md`: sección APK/variante actualizada con `demoEntrega`, comando, ruta esperada, estado unsigned y advertencia de firma.

### Verificación del APK (sin firma)
- **Comando**: `.\gradlew.bat :app:assembleDemoEntrega` — **EXITCODE=0**.
- **Artefacto**: `app/build/outputs/apk/demoEntrega/app-demoEntrega-unsigned.apk` (28,330,089 bytes).
- **output-metadata.json**: `applicationId=com.example.espalearn`, `variantName=demoEntrega`, `versionCode=2`, `versionName=1.1-demo-entrega`, `outputFile=app-demoEntrega-unsigned.apk`, `minSdkVersionForDexing=33`.
- **SHA-256 (unsigned)**: `E0D919E114CB65FBFEDFAE05580FEEBAD40D40D91803DD78C990E21CE3AE13EF`.
- **Firma (unsigned)**: `apksigner verify --print-certs` => **DOES NOT VERIFY / Missing META-INF/MANIFEST.MF** (esperado en ese momento).
- **lintDemoEntrega**: `.\gradlew.bat :app:lintDemoEntrega` — **EXITCODE=0**.

### Firma de release (ejecutada)
- **Keystore nueva** (generada, fuera del repo):
  - Archivo: `%USERPROFILE%\.keystores\espalearn-release.jks` (PKCS12).
  - Alias: `espalearn-release`.
  - Algoritmo: RSA 2048, validez 9125 días (~25 años, hasta 2051-11-22).
  - DN: `CN=EspaLearn, OU=Entrega EV3 - Desarrollo Apps Moviles, O=DUOC UC, L=Santiago, ST=Region Metropolitana, C=CL`.
  - Contraseña: guardada en `%USERPROFILE%\.keystores\espalearn-release.password.txt` (ACL restringida al usuario; **no** en Git). Debe migrarse a un gestor de contraseñas y borrarse el archivo.
  - Huella del certificado (SHA-256): `71:71:10:9B:22:23:55:31:8D:85:C2:26:10:B6:53:28:AC:03:DD:48:2C:63:DD:24:32:91:93:61:04:82:82:F3`.
- **APK firmado**: `app/build/outputs/apk/demoEntrega/app-demoEntrega-signed.apk` (28,362,640 bytes).
  - **SHA-256 (signed)**: `E084CE323F58C6F562E033F4A47949C2ED700F1E1E729FAC624CFB4D969BF1E6`.
  - `apksigner verify --print-certs`: **VERIFIES** — Signer #1 DN coincide con el keystore; SHA-256 digest `7171109b222355318d85c22610b65328ac03dd482c63dd2432919361048282f3`.
- El APK `-unsigned.apk` se conserva para trazabilidad.

## Verificación ejecutada

| Comando | Resultado | Nota |
|---|---|---|
| `.\gradlew.bat :app:assembleDebug :app:assembleDemoLocal :app:lintDebug :app:lintDemoLocal` (baseline, inicial) | EXIT 1 | Fallo por `local.properties` con separador no escapado; corregido localmente (`sdk.dir=C\:/...`, archivo gitignored). |
| `.\gradlew.bat :app:assembleDebug :app:assembleDemoLocal` (baseline rerun) | EXIT 0 | Tras crear `local.properties`. |
| `.\gradlew.bat :app:lintDebug :app:lintDemoLocal --continue` (baseline limpio) | EXIT 0 | Tras limpiar intermedios de lint. |
| `.\gradlew.bat :app:testDebugUnitTest` (baseline) | EXIT 1 | 30 fallos preexistentes en `VerticalRepositoryTest`, todos por `IOException: Unable to rename ... perfil.preferences_pb.tmp ... multiple instances of DataStore for this file` (`FileStorage.kt:114`). No relacionados con esta entrega. |
| `.\gradlew.bat :app:assembleDebug :app:assembleDemoLocal :app:compileDebugAndroidTestKotlin :app:lintDebug :app:lintDemoLocal` (Tarea 1) | EXIT 0 |  |
| `.\gradlew.bat :app:assembleDebug :app:assembleDemoLocal :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest --tests "*Perfil*" --tests "*FechaCivilTest" --tests "*LocalAppRepositoryTest" --tests "*ConexionLocalStoreTest" :app:lintDebug :app:lintDemoLocal --continue` (Tarea 2) | EXIT 0 | Primer intento EXIT 1 por `showModeToggle` pasado a `rememberDatePickerState`; corregido moviéndolo a `DatePicker`. |
| `.\gradlew.bat :app:assembleDemoEntrega` | EXIT 0 | APK unsigned generado. |
| `apksigner verify --print-certs app-demoEntrega-unsigned.apk` | EXIT 1 | Esperado: unsigned. |
| `.\gradlew.bat :app:lintDemoEntrega` | EXIT 0 | Lint de la variante de entrega. |

## Hallazgos fuera de alcance / riesgos

- **Preexistente**: 30 fallos en `VerticalRepositoryTest` por manejo de DataStore temporal en Windows (múltiples instancias/rename). No tocado.
- **Firma pendiente**: `demoEntrega` no está firmado. No debe presentarse como APK de release instalable/actualizable hasta firmar con keystore acordado.
- **Tests instrumentados no ejecutados**: no hay emulador/dispositivo/AVD ni system images en esta máquina (`adb devices` vacío, `emulator -list-avds` vacío, sin `avdmanager`/`sdkmanager`). `BienvenidaTest` y `PreferenciasFechaNacimientoTest` compilaron (`compileDebugAndroidTestKotlin` OK) pero `connectedAndroidTest` falló con `No connected devices!`. Queda pendiente ejecutarlos en una máquina con emulador.
- **Suite completa unit test**: no se reejecutó completa por los 30 fallos preexistentes no relacionados; se ejecutaron filtros relevantes de perfil/fecha/persistencia/conexión local (todos verdes).
- **Push/merge/tag**: ejecutados al cierre (ver sección final).

## Publicación (ejecutada)

- **Rama feature**: `feature/cierre-bienvenida-fecha-apk` → push OK (`377000f`).
- **Merge a `feature/f3-groq-feedback`**: fast-forward OK (`5f92551..377000f`), push OK.
- **Merge a `main`**: fast-forward OK (`2e9a694..377000f`), push OK.
- **Tag**: `v1.1-demo-entrega` (annotated) creado en `377000f` y pushed (`refs/tags/v1.1-demo-entrega`).
- **APK firmado entregable**: `app/build/outputs/apk/demoEntrega/app-demoEntrega-signed.apk` (SHA-256 `E084CE323F58C6F562E033F4A47949C2ED700F1E1E729FAC624CFB4D969BF1E6`), firmado con keystore `espalearn-release` (huella `71:71:10:9B:...:82:F3`). El `.apk` firmado **no se commitea a Git** (artefacto de entrega, fuera del repo).
- **Keystore y contraseña**: en `%USERPROFILE%\.keystores\` (fuera del repo). Migrar contraseña a gestor y borrar `espalearn-release.password.txt`.

## Archivos relevantes tocados

- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml` (sin cambio; ya referencia `@xml/network_security_config`)
- `app/src/main/java/com/example/espalearn/MainActivity.kt`
- `app/src/main/java/com/example/espalearn/domain/FechaCivil.kt`
- `app/src/main/java/com/example/espalearn/domain/PerfilValidator.kt`
- `app/src/main/java/com/example/espalearn/model/Perfil.kt`
- `app/src/main/java/com/example/espalearn/model/state/EstadosEjemplo.kt`
- `app/src/main/java/com/example/espalearn/model/state/PerfilUiState.kt`
- `app/src/main/java/com/example/espalearn/navigation/AppNavHost.kt`
- `app/src/main/java/com/example/espalearn/repository/AppPreferencesStore.kt`
- `app/src/main/java/com/example/espalearn/ui/screens/bienvenida/BienvenidaScreen.kt`
- `app/src/main/java/com/example/espalearn/ui/screens/perfil/PerfilScreen.kt`
- `app/src/main/java/com/example/espalearn/viewmodel/PerfilViewModel.kt`
- `app/src/main/java/com/example/espalearn/viewmodel/ViewModelFactories.kt`
- `app/src/demoEntrega/res/xml/network_security_config.xml`
- `app/src/debug/java/com/example/espalearn/preview/BienvenidaScreenPreview.kt`
- `app/src/debug/java/com/example/espalearn/preview/NavegacionDemo.kt`
- `app/src/debug/java/com/example/espalearn/preview/PerfilScreenPreview.kt`
- `app/src/androidTest/java/com/example/espalearn/BienvenidaTest.kt`
- `app/src/androidTest/java/com/example/espalearn/PreferenciasFechaNacimientoTest.kt`
- `app/src/test/java/com/example/espalearn/domain/FechaCivilTest.kt`
- `app/src/test/java/com/example/espalearn/domain/PerfilValidatorTest.kt`
- `app/src/test/java/com/example/espalearn/repository/LocalAppRepositoryTest.kt`
- `app/src/test/java/com/example/espalearn/viewmodel/PerfilRestauracionTest.kt`
- `app/src/test/java/com/example/espalearn/viewmodel/PerfilViewModelTest.kt`
- `README.md`
- `docs/cierre-ev3-claudio-2026-11-28.md`
