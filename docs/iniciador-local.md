# Iniciador local portable — operación del PC

27/11/2026. Decisión de Felipe: elegir el uso de Groq en el **iniciador del servidor**, no en Android ni editando fuentes. El README principal es el instructivo público único; este archivo registra diseño y evidencia.

## Componentes

`scripts/iniciar_espalearn.py` (biblioteca estándar, Python3.10+) coordina:

1. Preflight Python/JDK21+/Docker/Compose Linux, sin cambiar el contexto global Docker.
2. Reserva lógica de destino: verifica8080 y la IP/8081 antes de MySQL, build o UAC. No adopta ni mata procesos preexistentes.
3. Uso del Compose existente `infra/compose.yaml`, proyecto`espalearn`, servicio`mysql`, volumen **espalearn_mysql-data** y `infra/.env`. No se cambia el esquema de despliegue MySQL anterior ni se crea otra base silenciosamente para la app actual.
4. Credenciales nuevas sólo si no hay archivo ni volumen previo. Aleatorias, fuera de Git. Si existe volumen sin archivo, falla de forma segura. Si el MySQL ya está sano, no se ejecuta `up` ni se reinicia.
5. Empaquetado Maven Wrapper con JDK, `-DskipTests clean package`, sólo cuando cambian fuentes/POM/config Wrapper o falta/se altera el artefacto. No equivale a ejecutar pruebas. Copia el JAR bajo nombreSHA256 a `.espalearn-local/` fuera de `target/`; no lo reemplaza abierto. No cambia AGP/Kotlin/Java Android.
6. Spring en loopback, perfil`demo`/FlywayV11/catálogo150; validación de lectura antes de abrir LAN.
7. Proxy fuera de Docker, sólo IP local elegida8081 → loopback8080. Lista de IPs explícitas (varios teléfonos), no una subred entera. No se presupone que el teléfono sea gateway: sirve también en router propio. No se abre MySQL a LAN.
8. Ventana supervisora en primer plano; Ctrl+C cierra sólo los dos hijos propios, conserva MySQL. No usa PID antiguo para detener otro servicio. No es un daemon/servicio con reinicio automático ni un arranque al encender el PC.

Los flagsCLI `--pc-ip`, `--telefono-ip` (repetible) y `--sin-groq` permiten preseleccionar únicamente datos no secretos; `--sin-configurar-firewall` se utiliza sólo si se verificó previamente una regla adecuada. La clave nunca es un flag. `.espalearn-local/estado.json` identifica modo configurado y procesos propios sin secretos; es informativo y debe corroborarse con proceso/salud reales, no es un certificado de disponibilidad deGroq.

Los parámetros alternos de `Demo` se usan para comprobación aislada (otro proyecto, servicio, esquema, puertos y runtime). No son un cambio automático de destino en el producto ni trasladan identidades/progreso.

## Groq: operación, no código

Menú de inicio: **1 sin IA (default)** / **2 con IA**. ConIA pide límite diario1–12 y clave por`getpass`, sólo terminal interactivo. Nunca por argumentos/tubería/chat, ni archivo del iniciador oAPK. El proceso Java recibe la clave en entorno; puede ser inspeccionable por administradores del equipo, no es una caja fuerte contra su propio administrador. Se vuelve a pedir al arrancar conIA; no se guarda para el siguiente inicio.

El iniciador limpia Groq/Spring/datasource/opcionesJava heredadas antes de formar su entorno. Nunca pasa la contraseña root a Java. Las salidas que pueden contener secretos (`docker compose config`) se capturan sólo en memoria, sin imprimirlas ni guardarlas como diagnóstico. UAC sólo configura firewall antes de pedir la clave; no recibe claves.

Cambiar modo implica Ctrl+C y nuevo arranque **entre operaciones**, reutilizando MySQL y JAR. No se recompila por cambiar modo; no hay endpoint administrativo remoto sin autenticar. La app no puede habilitar el proveedor global, conocer/modificar claves, presupuesto o facturación.

Límites: modelo`openai/gpt-oss-20b`, intentos/díaUTC configurableshasta12, tokensinternos4096, reserva512, máximogeneración256,timeout4s,sinretry. No se reinician las filas `presupuesto_groq`; configuración activada no acredita disponibilidad del proveedor o cuota efectiva ni significa saldo/coste garantizado. LOCALesfallbacknormal. Las consultas históricas no generan ni se convierten retroactivamente enIA.

## Red y firewall

- `servidor_demo_lan.py`: mismo protocolo/rutas/bodylimits y proxyloopback del corteLAN; acepta repetir`--telefono-ip`, sin identificadores hardcodeados. Puertos alternos sólo para aislamiento; Android usa8081.
- Windows: `firewall_demo_local.ps1` sigue gestionando únicamente su regla/grupo, pero identifica la interfaz por la IP real y admite varios clientes. Ya no exige teléfono=gateway. No cambia perfilred ni desactiva firewall. La operación real UAC de esta revisión no se ha aplicado sobre la regla de la demo en marcha; sólo sintaxis validada.
- Linux: instrucción de regla UFW concreta en README, sin alterar reglas automáticamente. No se afirma validación física ejecutada en Linux/macOS.
- La API carece de autenticación de producción. HTTP se permite sólo a host lógico `espalearn.test` en varianteAndroiddemoLocal y sólo se resuelve a RFC1918. El operador debe usar red propia, no publicar este servicio a Internet.

## Preservación y transición de la demo actual

**Traspaso real autorizado y realizado27/11:** respaldo fresco SQLcompleto/configprivada ydatos de todas las tablas, identidad de procesos revalidada antes de detener únicamente Spring/proxy anteriores. MySQL no se detuvo ni cambió de proceso/volumen. Nueva ventana del iniciador conGroqOFF, mismaIP/puertos/clientes/regla. **12lecturasHTTPidénticas ydumpdeDATOSantes/despuésconSHA256idéntico**, incluidospresupuestos/historia/Flyway. ContadorrealUTC27sigue1/259; no restauraciónSQLni llamadaGroqnueva. No se instaló otraAPK, no se tocóperfil del teléfono.

El preflight sigue rechazando8080ocupado: no adopta o mata una instancia ajena automáticamente. La ventana actual supervisa sus propios Spring/proxy; cambiar modo requiereCtrl+C y nuevo arranque. Comprobada saludPC200 después del traspaso; sinUSBpara repetirlecturainstrumental, **Felipe confirma expresamente después del cambio: «Sí, el mapa carga correctamente» al reabrir en el teléfono**. No se le pidió iniciar otro recorrido. Confirmación privada`confirmacion-usuario-traspaso.json`. Evidencia privada`operatividad-lan/traspaso-iniciador-estado.json` yrespaldo`respaldos/antes-iniciador-local-20261127-113526/`.

La APK actual conserva configuración LAN y no requiere otro cambio Android para este iniciador. Firma release/variante de entrega sigue siendo una tarea separada; generar un APKdefaultreleaseconexample.invalidno la resuelve. No se afirma migración a Mint ni distribución remota de estos cambios antes de commit/push autorizado.

## Comprobaciones de este corte

- Requisitos `--comprobar`: Python/JDK/Docker/Compose disponibles en Windows, sin modificar servicios.
- 11 checks puntuales de arranque/entorno/seguridad, no ampliación de cobertura móvil ni nueva ejecución de las suites históricas.
- Arranque real **aislado**: proyectoDocker`espalearn-iniciador-verificacion`, MySQL`mysql-test`/esquema`espalearn_test`/puerto33427, Spring18084, proxy18081; buildMavenWrappercorrecto enWindows. OFF → ON con clave FICTICIA → OFF, sóloGETdecatálogo/salud, sin POSTfeedback/proveedor real. V11/150 validados, filafixturecontadores2/100preservada enlasdosreconfiguraciones. Proxy permite lista explícita de clientes; saludPC200.
- ONficticio comprueba propagación/configuración, **no autenticidad de una clave ni una nueva generación remota**. La única llamada real previa sigue siendo evidencia separada y su autorización está consumida.
- Hijos propios cerrados, contenedor/red/volúmenes **sólo del proyecto aislado** eliminados. No aplicar esa limpieza al proyecto de datos reales.
- Primer intento aislado falló antes de arrancar: `docker compose config` omitía servicio`mysql-test` sin activar su perfil. Se añadió perfil sólo al objeto de pruebas; flujo normal sigue usandoúnicamentemysql. Error/informe conservados, no contado como éxito.
- Registros privados: `%LOCALAPPDATA%/EspaLearn/operatividad-lan/{iniciador-comprobacion*.log,iniciador-aislado/resultado.json}`. No se copian fixtures/secretos a Git.

El traspaso de la demo actual ya está hecho. Siguen sin acreditarse arranque físico en otroPC, validación real deGroq desde este iniciador, rebootcompleto, firma final o aceptación docente. No se retoman las suites de cobertura aplazadas ni se afirma completado el 80% exclusivamente unitario.
