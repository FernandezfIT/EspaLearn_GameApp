# EspaLearn

Aplicación Android académica de acercamiento al español para niños y niñas turcohablantes. Implementa perfil/avatar, un mapa de **150 palabras en 50 bloques**, tres etapas por recorrido, historial, progreso y repaso separado. Android se conecta a **Spring Boot + MySQL en un PC**. Groq aporta frases opcionales; sin IA se utiliza refuerzo local y se puede completar igualmente el recorrido.

**Este README es la guía de instalación y uso local.** Diseño, contratos, verificaciones y antecedentes están en [docs/README.md](docs/README.md). No es una aplicación autónoma offline ni un servicio alojado en Internet. No se afirma validación lingüística/pedagógica ni entrega académica aprobada.

## 1. Qué necesitas

### PC servidor

- Windows o Linux, conectado a una **red propia y controlada**. Puede ser un router Wi-Fi propio o el punto de acceso del teléfono.
- **Python 3.10+**, **JDK 21+** (`java` y `javac` en PATH, JAVA_HOME coherente), **Docker con Compose** instalado y funcionando para tu usuario. En Docker Desktop usar contenedores Linux. No se necesita Maven global: se incluye Maven Wrapper.
- Git para obtener el proyecto. Internet para las descargas iniciales de Maven/dependencias/MySQL y, después, sólo si se utiliza Groq. En Linux, curl o wget para la primera descarga del Wrapper.
- Poder autorizar **TCP8081 exclusivamente desde los teléfonos indicados**. No se requiere abrir puertos del router a Internet.

### Teléfono

- Android **13/API33 o posterior** y APK de la variante de entrega **demoEntrega** (o `demoLocal` para verificación).
- Conectividad con el PC por la red local. Estar en la misma Wi-Fi no basta si hay aislamiento de clientes/red de invitados.
- USB/ADB sólo si lo usas para instalar o desarrollar; **no es necesario para jugar**.

> El iniciador no depende de rutas de Felipe, seriales ADB, una interfaz llamada Wi-Fi 2 o una IP fija. La comprobación integral de esta versión se realiza en Windows; no presentar eso como una prueba física ya ejecutada en Linux/macOS.

## 2. Obtener el código y la APK

```bash
git clone --branch feature/f3-groq-feedback --single-branch https://github.com/FernandezfIT/EspaLearn_GameApp.git
cd EspaLearn_GameApp
```

La copia debe contener `scripts/iniciar_espalearn.py`. Si no está, el corte del iniciador todavía no está publicado en esa copia: actualizar a un corte que lo incluya o recibir una copia completa. Git **no transporta** la base de datos, contraseñas ni perfil del teléfono de otro equipo.

Usa la APK `demoEntrega` proporcionada por los responsables cuando exista un artefacto firmado/publicado por el canal acordado. **En este corte el APK `demoEntrega` se genera sin firmar**: la firma de release queda pendiente de un acuerdo humano sobre keystore, alias y custodia. No se publica ni se versiona una clave privada.

Si sólo tienes el código, abre el proyecto en Android Studio con SDK37 y el JDK25 requerido por el daemon Gradle, y construye la variante de entrega:

```powershell
# Windows, desde la raíz:
.\gradlew.bat :app:assembleDemoEntrega
```

En Linux: `./gradlew :app:assembleDemoEntrega`. Archivo esperado: `app/build/outputs/apk/demoEntrega/app-demoEntrega-unsigned.apk` (sin firma; no instalar como release definitiva hasta firmarla). Esta variante hereda `release`, configura `DEMO_LOCAL=true`, apunta a `http://espalearn.test:8081/` y limita el cleartext HTTP a `espalearn.test`.

La variante `demoLocal` sigue disponible para verificación LAN con firma debug:

```powershell
.\gradlew.bat :app:assembleDemoLocal
```

Archivo: `app/build/outputs/apk/demoLocal/app-demoLocal.apk`. **`demoLocal` es verificación, no release académica definitiva**. La variante `release` predeterminada tampoco es el entregable LAN.

Instala la APK en un teléfono compatible. **Si ya tienes EspaLearn, comprueba la firma y respalda antes de actualizar. No desinstales ni borres datos para resolver un conflicto de firmas.** Un APK sin firma o firmado con otra clave no actualiza una instalación existente; se necesita firma compatible o un procedimiento de migración acordado. La firma definitiva se gestiona por separado y nunca se publica con sus secretos.

## 3. Identificar las direcciones de tu propia red

Necesitas dos datos, que pueden cambiar al reconectar:

1. **IPv4 del PC** en esa red: `ipconfig` en Windows o `ip -4 addr` en Linux. Elige la del adaptador conectado al teléfono/router, no VPN, Docker, loopback ni adaptadores desconectados.
2. **IPv4 del teléfono**: Ajustes → Wi-Fi → red conectada → detalles/IP. Para varios teléfonos, anota cada IP.

**Si el PC usa el hotspot del teléfono**, la puerta de enlace de ese adaptador suele ser la IP del teléfono. **Si ambos usan un router, la puerta de enlace es el router, no el teléfono**: usa la IP real del teléfono.

Se admiten IPv4 privadas `10.x.x.x`, `172.16.x.x`–`172.31.x.x` o `192.168.x.x`. No introducir `http://`, puertos ni `10.0.2.2`: esta última es exclusivamente un alias del emulador Android.

## 4. Arrancar todo desde el iniciador

Abre un terminal **normal, no administrador**, en la raíz del repositorio. Comprueba los requisitos:

```powershell
# Windows
python scripts/iniciar_espalearn.py --comprobar
python scripts/iniciar_espalearn.py
```

```bash
# Linux
python3 scripts/iniciar_espalearn.py --comprobar
python3 scripts/iniciar_espalearn.py
```

Si Windows sólo abre Microsoft Store al escribir `python`, utiliza el Python instalado (`py -3` en lugar de `python`) o corrige PATH.

El iniciador:

1. Comprueba herramientas y puertos. **Si ya existe un servidor en8080, no lo mata ni lo adopta automáticamente.** Detén primero su iniciador anterior de forma controlada. Si utilizabas un arranque manual, prepara respaldo y parada controlada antes del traspaso; no ejecutes los dos a la vez ni sustituyas la base.
2. Pide IP del PC e IP(s) de teléfono autorizadas, separadas por coma.
3. Ofrece **1: sin Groq** o **2: con Groq**. La opción1 es predeterminada.
4. En instalación nueva genera contraseñas locales aleatorias en `infra/.env` (ignorado por Git); conserva el archivo si ya existe. No lo compartas ni reemplaces por la plantilla. Si existe un volumen previo y faltan credenciales, **se detiene en lugar de inventar otras**.
5. Arranca MySQL persistente con Compose, sin borrar volúmenes; un MySQL ya sano no se reinicia. Empaqueta Spring automáticamente cuando cambian sus fuentes y congela el JAR usado fuera de `target/`.
6. En Windows ofrece crear, con UAC, una regla limitada al Python/IP/interfaz/clientes elegidos. No desactiva el firewall ni cambia el perfil de red.
7. Inicia Spring sólo en `127.0.0.1:8080`, valida el catálogo150 y abre el acceso limitado `IP_DEL_PC:8081` hacia Spring. MySQL queda en loopback3307, nunca accesible directamente desde el teléfono.

**Deja esa ventana abierta** mientras se utiliza la app. El primer arranque puede tardar por las descargas. Los registros de arranque/compilación están en `.espalearn-local/` y no deben publicarse.

### Firewall Linux

El iniciador no modifica automáticamente el firewall Linux. Si utilizas UFW y está activo, autoriza sólo los clientes concretos. Sustituye los marcadores por tus IP reales; repite por teléfono:

```bash
sudo ufw allow proto tcp from IP_DEL_TELEFONO to IP_DEL_PC port 8081 comment 'EspaLearn demo local'
```

No abras3307/8080, no permitas cualquier origen y no desactives el firewall. Con otro firewall aplica una regla equivalente. La restricción IP del acceso LAN sigue activa, pero **no es autenticación criptográfica ni HTTPS**: no usar esta demo en una red pública/institucional sin control ni exponerla a Internet.

## 5. Usar la app

1. Con el iniciador indicando que está listo, abre EspaLearn.
2. En **Servidor local**, introduce **sólo la IPv4 del PC**, y pulsa **Guardar y conectar**. Después puedes cambiarla desde **Opciones → Servidor local**. Concede el permiso de red local si Android lo solicita.
3. Configura un perfil ficticio si es una instalación nueva. El mapa debe indicar150 palabras y50 bloques. Inicia y completa los recorridos desde el teléfono.
4. Si cambias de red/IP, detén el iniciador entre operaciones, arráncalo con las direcciones actuales, actualiza la autorización de firewall y cambia la IP en la app. **No recompiles ni borres perfil/Room.**

La conexión se guarda separada del perfil, avatar, identidad y avance. Cada teléfono tiene su propia identidad; no se copian los datos de un emulador. Una PC con una base nueva empieza sin los recorridos de otra PC: para trasladar historial se necesita exportar/importar la base con respaldo y autorización, no basta Git.

## 6. Activar o desactivar Groq, sin tocar código

En el paso de modo del iniciador:

- **1 — Sin Groq:** no solicita clave; las nuevas etapas usan refuerzo local. No hace llamadas a Groq.
- **2 — Con Groq:** pide el límite de intentos por día UTC (1–12, predeterminado12) y la **clave propia de Groq con entrada oculta en el terminal del PC**. La clave sólo pasa al entorno de Spring; no se guarda en archivos del iniciador, APK, argumentos o Git. Se vuelve a pedir en cada arranque con IA.

Para cambiar el modo, termina con **Ctrl+C**, espera el cierre y vuelve a ejecutar el iniciador eligiendo1 o2. Hazlo entre operaciones del teléfono; no hay que editar fuentes, recompilar Android o cambiar de APK. El arranque reutiliza su JAR si las fuentes no han cambiado.

El modelo configurado es `openai/gpt-oss-20b`; necesitas que tu cuenta lo tenga disponible y verificar sus cuotas/condiciones. Límites del servidor: 4096tokens internos/díaUTC, reserva512, máximo256tokens generados por petición, timeout4s, sin reintento automático. **Los contadores son persistentes, globales a esa base y no se reinician al cambiar modo o arrancar. No equivalen al saldo del proveedor ni garantizan coste cero.**

Seleccionar IA no garantiza una frase remota: clave incorrecta, cuota agotada, timeout o respuesta inválida degradan a refuerzo local sin bloquear el avance. El texto remoto aceptado se identifica como IA y se conserva para consulta. No se regeneran automáticamente etapas antiguas al activar el modo; las fichas históricas sólo consultan. La clave nunca debe introducirse en la app ni publicarse en capturas/chat.

## 7. Apagar y conservar datos

1. Finaliza la operación del teléfono y pulsa **Ctrl+C** en el iniciador. Cierra **sólo su Spring y su acceso LAN**. No mata otros Java/Python ni borra datos. Usa este cierre normal; cerrar el terminal a la fuerza no es un procedimiento de apagado verificado.
2. MySQL sigue en Docker para conservar/disponer de la base. Si también quieres pararlo, desde la raíz:

```bash
docker compose --env-file infra/.env -f infra/compose.yaml stop mysql
```

3. La regla Windows permanece para esas IP concretas. Para retirarla, desde PowerShell elevado:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/firewall_demo_local.ps1 -Accion Quitar
```

En UFW retira la regla específica que agregaste. Al volver a utilizar la demo, vuelve a preparar la autorización correspondiente.

**No uses `down -v`, no borres el volumen `espalearn_mysql-data`, no edites migraciones aplicadas ni restaures respaldos antiguos automáticamente.** Respalda MySQL y conserva `infra/.env` por un canal privado. Git y la APK no son respaldos de datos. Apagar el PC interrumpe la disponibilidad; coordina con quien pruebe la app.

## Problemas frecuentes

| Síntoma | Qué revisar |
|---|---|
|8080 ocupado|Hay otro backend. No matar procesos al azar; detener su iniciador y conservar la base antes de la transición.|
|No conecta/mapa no carga|IPPC actual, IPteléfono autorizada, firewall, red propia sin aislamiento, iniciador abierto. No usar10.0.2.2enfísico.|
|Muestra sólo refuerzo local|Modo1; o, enmodo2, cuota/clave/conectividad/respuesta. Los errores de proveedor no bloquean el recorrido.|
|Mi historial no aparece en otra PC|Es otra base, no una sincronización mediante Git. No borrar ni sustituir datos; preparar migración respaldada.|
|No actualiza la APK|Revisar firma compatible/Androidmínimo. No desinstalar para resolverlo.|
|Falla al empaquetar Spring|JDK21+, JAVA_HOME, Internet para Wrapper/dependencias y `.espalearn-local/compilacion.log`. No requiere Maven global.|

## Alcance y documentación

No hay despliegue AWS/Azure; la nube es una propuesta futura. Esta demo depende del PC y de su red. Pruebas, límites académicos, atribuciones de contenido OpenMoji y seguimiento de Felipe Fernández/Claudio Novoa están en el [índice técnico de docs](docs/README.md). Los manifiestos/snapshots del catálogo se conservan como datos editoriales versionados, no se modifican por reorganizar este instructivo.

Usar sólo nick/edad ficticios e ilustraciones autorizadas; nunca fotos, voces o identificadores de menores.
