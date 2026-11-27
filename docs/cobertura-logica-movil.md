# Cobertura lógica móvil — alcance v1 y medición real

> **Alcancedelresultado:** las métricas siguientes pertenecen al corte **preLAN/publicadobdb8d72**. La conexiónconfigurable nueva de`demoLocal` sólo tiene9comprobacionesunitariaspuntuales yverificaciónoperativafísica, no coberturaagregada nueva. No trasladar los porcentajes históricos al códigoLANactual.

> **27/11: trabajo de tests aplazado por petición expresa de Felipe.** No continuar reforzando unitarias sin nueva indicación ni marcar80%JVMcumplido. Se pasó al[panelGroqreal, ya verificado](f3-panel-groq-real.md), con proveedorrestauradoOFF. Las cifras/alcance siguientes permanecen vigentes.

26/11/2026, Windows. Usuario eligió **≥80% de líneas, informando ramas sin umbral**, antes de medir. No se cambió el alcance después de conocer resultados.

## Resultado y significado

| Ejecución | Líneas cubiertas/total | Líneas | Ramas cubiertas/total | Ramas |
|---|---:|---:|---:|---:|
| Sólo193 unitarias JVM |1282/1832|**69,98%**|764/1336|57,19%|
| Unión JVM+21instrumentadas aisladas |1632/1832|**89,08%**|910/1336|68,11%|

**La unión supera80% de líneas, pero sólo unitarias NO.** La pauta conservada habla de pruebas unitarias. La elección del usuario fija nuestra métrica de líneas, no autoriza a atribuir al docente aceptación de sumar instrumentadas para ese indicador. **Mantener pendiente ≥80% sólo unitarias/confirmación docente del alcance del indicador; no cerrar EV3/F5 o TE03 con este89,08% sin esa salvedad.** Ramas no tienen umbral aprobado;68,11% no es80%.

No se promedian porcentajes: JaCoCo une los probes de ambos tipos de pruebas sobre los mismos IDs de clases. No se suma el backend/Python ni el porcentaje de palabras del jugador. No es evidencia de corrección completa, dominio del alumno o revisión nativa/pedagógica.

## Denominador fijado antes de medir

[`cobertura/alcance-logica-v1.json`](../cobertura/alcance-logica-v1.json) clasifica69fuentes escritas a mano: **46incluidas,23excluidas con motivo individual**. Toda fuente .kt/.java nueva se incluye por defecto hasta revisión expresa. Interfaces sin código cuentan0líneas, no100%; clases no cargadas también forman parte del XML y del total.

Incluidos completos: dominio/validación, modelos/estados reales, datos/DTO, DataStore/Room/adaptadores, repositorios reales, ViewModels/factories, platform (captura/háptica/permisos), AppContainer/Application/Activity, **toda navegación** y mappingsUI. No se eliminan clases internas/coroutines/lambdas para inflar el resultado. La navegación y varios adaptadores contienen pegamento Compose/Android: se mantienen íntegros de forma conservadora.

Exclusiones explícitas: pantallas/componentes/tema de presentación, dos archivos de ejemplos/doble de preview; no repositorios reales. La duplicidad/bloqueo/cierre/validación siguen incluidos en ViewModels/dominio/repositorio. El XML bruto conserva también la presentación: el informe lógico usa los contadores `sourcefile` de las46fuentes, evitando sumar dos veces líneas de clases internas.

R/BuildConfig/Room`*_Impl` generados no pertenecen al inventario escrito a mano. Se usan filtros estándar JaCoCo de bytecode sintético Kotlin, no filtros ad-hoc de métodos de negocio. No se movió código de producción para aumentar el porcentaje.

El script falla si el XML omite una fuente incluida, duplica una fuente, tiene contadores negativos o no tiene líneas ejecutables. El umbral se compara con enteros: un79,999% no pasa por redondeo. Mantiene todas las fuentes en JSON/tablaHTML, incluidas las de cobertura0.

## Herramientas y seguridad

- AGP9.3.3/Gradle9.5/Kotlin2.2.10/Java25 existentes, **sin migraciones de dependencias de la app**. JaCoCo0.8.14 fijado (soportaJava25).
- `-Pcobertura=true` habilita cobertura JVM yAndroid sólo para debug. Sin la propiedad, ambas desactivadas. La dependencia CLI es configuración de herramientas, no `implementation` ni parte del APKnormal.
- AGP crea el informe JVM. La agregación experimental documentada requiere AGP≥9.5; **no se actualiza AGP**: tarea `informeCoberturaCombinada` usa CLI0.8.14, dos datos de ejecución y todos los directorios originales de clases Java/Kotlin.
- La CLIanalizó218clases con código reportable;288archivos.class originales conservados como huellas (incluye sintéticos). Sin advertencias de IDs/bytecode incompatibles. El publicador combinado exige log exitoso de CLI y rechaza WARN/ERROR/mismatch. Una modificación posterior exige recomputar/repetir pruebas, no reciclar `.ec` a ciegas.
- **AVDdedicado EspaLearn_F4_Verificacion/5556**, Spring8082/MySQLespalearn_test temporales, GroqOFF/sinclave.21instrumentadas completas aprobadas con agente. Entorno temporal limpiado.
- **Nunca `connected...` sin seleccionar dispositivo** mientras esté5554 conectado. En esta medición no se instaló, reinició ni borró la demo5554, no se llamó a Groq ni se tocó MySQLprincipal.
- Al terminar se reconstruyó el APKnormal sin propiedad: no contiene propiedades/clases de agenteJaCoCo. No se reinstaló. JAR/APK desplegados deV11 conservan las huellas de instalación.

## Reproducción

Desde raíz del repo, con el SDK/JDK existentes. No es un comando de despliegue ni autorización para tocar el dispositivo personal.

```bash
./gradlew :app:createDebugUnitTestCoverageReport -Pcobertura=true
python scripts/informar_cobertura.py --tipo unitarias \
  --xml app/build/reports/coverage/test/debug/report.xml \
  --salida app/build/reports/coverage/logica-unitarias --solo-informar
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest -Pcobertura=true
```

Para instrumentación se necesita preparar **otro** MySQLespalearn_test y Springdemo8082/GroqOFF, con las migracionesV11 y el fixture6`mapa-android-6-v1` descrito en [mapaAndroid](mapa-android.md). El fixture sólo pertenece a esa base temporal: no insertar en demo3307. AVD5556dedicado limpio; APKs recién construidos con cobertura. En Windows se usó el helper completo auditado `LOCALAPPDATA/EspaLearn/pruebas-cobertura/verificar_android.py`, no el actualizador de demo. Conserva preparación/seed/puertos/limpieza exactos de esta ejecución. En otro sistema adaptar el arranque aislado, no asumir repositorio/AVD/base transportados por Git.

Con ese entorno aislado listo, instalación y runner **sólo5556**:

```bash
adb -s emulator-5556 install -r -t app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5556 install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5556 shell am instrument -w \
  -e runBackendTests true -e backendTestUrl http://10.0.2.2:8082/ \
  -e coverage true -e coverageFile /data/user/0/com.example.espalearn/files/cobertura.ec \
  com.example.espalearn.test/androidx.test.runner.AndroidJUnitRunner
# Exigir OK (21 tests), sin fallos ni pruebas de backend omitidas.
python scripts/extraer_cobertura_android.py
./gradlew :app:informeCoberturaCombinada -Pcobertura=true > jacoco-combinada.log 2>&1
python scripts/informar_cobertura.py --tipo combinada \
  --xml app/build/reports/coverage/combinada/report.xml \
  --registro-jacoco jacoco-combinada.log \
  --salida app/build/reports/coverage/logica-combinada
```

`extraer_cobertura_android.py` verifica nombreAVD, fija5556, sólo lee un archivo y usaTAR para preservar exactamente sus bytes. No inicia pruebas, instala nada ni admite seleccionar5554. Un `.ec` ausente/vacío o XML incompleto bloquea el informe. La CLI vuelve a ejecutar análisis en cada petición para conservar diagnóstico, aun con caché de configuración Gradle.

`--solo-informar` permite conservar el informe de unitarias que falla el umbral: suJSON muestra`cumpleLineas=false`. No usar esa opción para declarar un guard aprobado. El comando combinado sin esa opción devuelve1 si no llega80. El publicador no verifica la semántica de las pruebas ni acredita aprobación docente.

## Evidencia retenida

`%LOCALAPPDATA%/EspaLearn/pruebas-cobertura/`:

- `unitarias-inicial/{resultado.json,index.html,report.xml,unitarias.exec,raw-jacoco.zip}`.
- `combinada/{resultado.json,index.html,raw-jacoco.zip}`: XML+HTMLJaCoCo brutos y tabla lógica por archivo, hashes de fuentes/manifiesto/XML/log.
- `instrumentadas.ec`, `clases-informe.json`, `app-cobertura5556.apk`, testAPK, logsGradle/runner y`resultado-final.json`.
- **193JVM/21instrumentadas/78Python aprobadas**, lint0errores/24advertencias; XML inspeccionados. Los19tests Python nuevos verifican el cálculo/guard/extracción; sus fixtures NO contribuyen a cobertura móvil. Backend no cambió ni se reejecutó en esta fase:66/56son evidencia de la integración150 anterior.

Primer intento de transporte: todas21pasaron, pero`exec-out dd` mezcló estadísticas remotas con el binario y laCLIlo rechazó. Se conserva ese archivo/log y **no se usa**. Una recuperación sin repetir no validó identidad y tampoco se usó; finalmente se repitieron las21desdeentorno limpio y se extrajo porTAR. Última pasada21aprobada yCLIcorrecta, sin recortar/reparar probes ni ocultar el intento. La configuración tuvo un error inicial `inputs.dirs` corregido a`inputs.dir`; no afectó la app instalada.

## Siguiente trabajo

Para la lectura estricta de la pauta, priorizar pruebas unitarias hasta≥80% sin reducir el alcancev1. Las principales áreas no ejercitadas sólo en JVM son navegación/Compose y adaptadores Android/DataStore/factories; requerirá dobles adecuados o un entorno Android para JVM compatible, no tests tautológicos ni anotaciones para excluir código. Mantener separados también los futuros resultados.

Después: panelGroqrealtrascierre con autorización y cuotaFree acotada, manual150/dispositivo/red, releasefirmada/HTTPSprotegido y cierreacadémico. No se ha firmado release, hecho commit/push ni desplegado remoto.

Referencias técnicas leídas: [Android: cobertura y requisitos de agregación](https://developer.android.com/studio/test/coverage-report), [JaCoCo0.8.14/Java25 y filtros Kotlin](https://www.jacoco.org/jacoco/trunk/doc/changes.html).
