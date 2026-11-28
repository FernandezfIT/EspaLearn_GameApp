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

### Verificación del APK
- **Comando**: `.\gradlew.bat :app:assembleDemoEntrega` — **EXITCODE=0**.
- **Artefacto**: `app/build/outputs/apk/demoEntrega/app-demoEntrega-unsigned.apk` (28,330,089 bytes).
- **output-metadata.json**: `applicationId=com.example.espalearn`, `variantName=demoEntrega`, `versionCode=2`, `versionName=1.1-demo-entrega`, `outputFile=app-demoEntrega-unsigned.apk`, `minSdkVersionForDexing=33`.
- **SHA-256**: `E0D919E114CB65FBFEDFAE05580FEEBAD40D40D91803DD78C990E21CE3AE13EF`.
- **Firma**: `apksigner verify --print-certs` => **DOES NOT VERIFY / Missing META-INF/MANIFEST.MF** (esperado: APK sin firmar).
- **lintDemoEntrega**: `.\gradlew.bat :app:lintDemoEntrega` — **EXITCODE=0**.

### Decisión de firma (bloqueada, Opción C)
- El usuario indicó avanzar sin firmar por ahora. No se generó ni se compartió keystore/clave privada. La firma de release queda pendiente de acuerdo humano sobre keystore, alias, custodia y proceso. El APK generado es **no instalable como actualización firmada** hasta que se firme con la clave acordada.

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
- **Sin verificación en dispositivo físico**: no se ejecutó instrumentación en dispositivo/emulador desde esta sesión; los tests instrumentados agregados (`BienvenidaTest`, `PreferenciasFechaNacimientoTest`) fueron compilados (`compileDebugAndroidTestKotlin`) pero no ejecutados en un runner Android aquí.
- **Suite completa unit test**: no se reejecutó completa por los 30 fallos preexistentes no relacionados; se ejecutaron filtros relevantes de perfil/fecha/persistencia/conexión local.
- **No push/merge/tag/publicación**: ningún artefacto fue publicado; rama local.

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
