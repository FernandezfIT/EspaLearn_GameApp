# Demo local en teléfono — conexión operativa

> Evidencia de la preparación inicial Windows/hotspot. Para desplegar en otra PC/red, seguir el [README principal](../README.md) y el [iniciador portable](iniciador-local.md). Los scripts parciales de acceso citados abajo no sustituyen el arranque completo ni el menú de Groq del iniciador nuevo.

27/11/2026. Trabajo LOCAL posterior al corte publicado `bdb8d72`. Felipe eligió teléfonoAndroid ysu punto de accesoWi-Fi; después confirmó **IPdelPCconfigurable desde la app**. No nube, contratación o nueva activaciónGroq.

## Resultado comprobado

- TeléfonoXiaomi25069PTEBG/Android16/API36, misma aplicación`com.example.espalearn`. Firma debug compatible con la instalada.
- `demoLocal` compilada e instalada con`adb install -r -t`, **sin desinstalar/clear**; respaldfrescoSQL/APKanterior/privados. Antes de abrir, preferencias y archivos anteriores idénticos byte a byte.
- Usuario guardó la IPdesde«Servidor local» yconfirmó el mapa150. Se verificó la persistencia tras cerrar/reabrir app yleer la configuración desde archivo separado.
- Perfil/UUID/avatar/marco yrestopreferencias conservados. El guard detectó cambios en nick/edad DESPUÉSdeinstalar; Felipe confirmó expresamente que loseditó él. Se conservaron sus nuevos valores, sin restaurar losantiguos.
- El aprendiz del teléfono ya tenía **0/150 antes de la actualización**, y sigue0/150/0de50trasla comprobación. No se fusiona ni sustituye por el aprendiz del emulador ni se convierte progresoEV2 en completadosservidor. No se inició, cerró odescartó un recorrido por el asistente.
- Al revisar foto privada apareció bajo contraste del mapa con tema oscuro/dinámico: se fijaron colores de texto/botón/track sobre sus fondos claros propios. Segundaactualizacióncompatible conotrorespaldo fresco que incluye las ediciones de perfil. Captura posterior abierta e inspeccionada, legible.
- Groq sigueOFF; Spring8080/MySQL3307no se reiniciaron ni expusieron. Verificación desde elteléfono alaccesoLAN devuelveHTTP200/catálogo150; no esUSBreverse.

**Esta es una compilación de verificación firmada con la clave debug existente, NO la APKreleaseacadémica final.** La firma final siguependiente. **Verificación posterior27/11:** Felipe completó elrecorridoenelfísico; GETconfirmó NORMALCOMPLETADO/lastresetapas/3de150y1de50. FeedbackLOCALenlastresetapas, esperado conGroqOFF; contadorinterno sigue1intento/259tokens delapruebarealprevia, sin nuevageneración. Sólo elusuario inició/cerró, asistenteconfirmóporGET/SELECT. Evidencia privada`recorrido-fisico-completado.json`. La verificación realizada acredita configuración/lectura/mapa/persistencia, no inventa una ejecuciónmanual150.

## Arquitectura conservadora

```text
Teléfono en su hotspot
   → PC-IP:8081 [acceso temporal restringido]
   → 127.0.0.1:8080 [SpringV11 intacto]
   → 127.0.0.1:3307 [MySQLDocker persistente]
```

- El acceso responde sólo al teléfono indicado y al propioPC, bind aIPprivada concreta, nunca0.0.0.0. Tiene rutas/métodos limitados, tamañoJSON/límitesdeconcurrencia ysinproxyHTTPabierto/redirectexterno. No escribe credenciales/UUID/cuerpos enlogs.
- ReglaWindows **EspaLearn-DemoLocal-8081**, consentida porFelipe yconfirmadaUAC: TCP8081, sóloIPdelPC/interfazhotspot/desdeteléfono/programaPython, EdgeTraversalBlocked. No se cambióperfilPublicdelWiFi ni desactivófirewall. Sóloesa regla se crea/reemplaza/retira; no abrir3307/8080.
- `scripts/servidor_demo_lan.py` usa biblioteca estándarPython. EsaccesoHTTPdedemoprivada, **no autenticación/TLSdeproducción**. No reutilizar enWiFiinstitucional/nube/Internet. La restricción porIPnoequivalea identidad criptográfica.
- Android usa nombre lógico fijo **espalearn.test:8081** yresolverOkHttp privado hacia laIPconfigurada. No consultaDNSparaesenombre; sólo IPv4RFC1918. No aceptaURL/credenciales/puertos/direccionespúblicas/loopback. Redirecciones yreintentosautomáticos deshabilitados.
- Sólo`src/demoLocal` permite HTTP a`espalearn.test`; **no cleartextglobal**. Main/release siguenestrictos ydebug conserva10.0.2.2del emulador. No se bajótargetSDKni amplióHTTPaInternet.
- Conexión guardada en`espalearn_conexion_local.preferences_pb`, separada deperfil/UUID/progreso. ModificarIPevictasockets/cancelapeticionesdelcliente para no reutilizardestinoanterior; no limpia perfil/Room ni claves de operaciones inciertas.

## Construcción y configuración

```powershell
.\gradlew.bat :app:assembleDemoLocal :app:lintDemoLocal
```

APKdeverificación:`app/build/outputs/apk/demoLocal/app-demoLocal.apk`. Antes de actualizar un teléfono existente: revisar firma, respaldarprivados consistentemente yusaractualizacióncompatible. **No desinstalar anteINSTALL_FAILED_UPDATE_INCOMPATIBLE**. La clave release distinta no puede sustituir automáticamente a la debug preservando datos.

Primer inicio: pantalla **Servidor local** → IPv4delPC sinhttp/puerto → **Guardar y conectar**. Después: **Opciones → Servidor local**. Si cambiaIPalreiniciarhotspot, ajustarallí; no recompilar ni borrarperfil. EnAndroidqueimplementeelpermisoLAN, concederlo desde elflujo normal.

## Preparar una demostración posterior

1. Encender elhotspot del teléfono yconectarPC. Sólo usar esta red propia, no cualquier Wi-Fi congatewayprivado.
2. Iniciar MySQL/Spring locales perfil`demo`,V11/catalogo150/GroqOFF, según[F1](f1-backend.md). El lanzador deLAN **no inicia ni reconfigura el backend**: exige que ya responda correctamente.
3. Desde PowerShellnormal enraízdelrepo:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\iniciar_demo_local.ps1 -Interfaz "Wi-Fi 2" -ConfigurarFirewall
```

Usar elaliasreal de la interfazhotspot si difiere. El lanzador obtieneIP/gateway actuales ylasmuestra, validaRFC1918, compruebaAPIsinmutaciones, solicitaUAC sólo para la regla limitada yiniciaacceso8081. **Dejar su ventana abierta**;Ctrl+CdetieneelaccesoLAN, noSpring/MySQL. Si hayunaccesoigualyaactivo no se duplica; si hayotrolistener no lo mataaciegas. No presupone quesaldoAzure/VMexistan niusa servicioscloud.

4. Introducir enapp laIPactual que muestraellanzador. ElPC ylosserviciosdeben permaneceractivos.
5. USBsólofuenecesariopararespaldar/instalar/inspeccionar; la conexiónoperativa usaWiFi. Unapublicaciónfutura debehacerHTTPS/autorización, nopublicarestehelpertal cual.

Al finalizar, detener el acceso y retirar su regla (solicitaUACsólo para laregla). También permite cerrar el proceso ensegundoplanousadoenesta comprobación:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\detener_demo_local.ps1 -QuitarFirewall
```

El script comprueba queelpuerto8081pertenecealhelperdeesterepo antesdedetenerlo. No mataSpring/MySQL. Alternativamente, enPowerShellelevado, `firewall_demo_local.ps1 -Accion Quitar` retira únicamente laregla, pero no detiene un proceso que sigaejecutándose.

`-Accion Ver` permite inspecciónsinmodificar; `Crear`requiereIPPC/IPteléfono/interfazreales. No borrarvolúmenesMySQLni datosdelapp paraapagarlademo.

## Evidencia y límites

Privada`%LOCALAPPDATA%/EspaLearn/operatividad-lan/`: reportespreflight/firma/mapa,2XMLcon9pruebasunitariasdeconexión/build/lint, metadatosproxy/firewall, APKsverificadas ycapturas. Contienen perfil/avatar personal: **no se copian alrepositorio**.

- Primerbackup:`respaldos/antes-telefono-demoLocal-20261127-101900/`.
- Backupactualizacióncontrasteconperfilactual:`respaldos/antes-demoLocal-contraste-20261127-103026/`.
- `telefono-demoLocal-instalado.json` identificaAPKactual; originalseconserva yno se restaura automáticamente.
- 9unitarias PUNTUALESnuevas, sinfallos/errores/omitidas;lintDemoLocal0errores/24advertencias. No se retomó eltrabajo de aumentar cobertura ni se reejecutaron las193anteriores,21instrumentadas o66/56backend. Esas son evidenciadelcorteprevio, **no resultadosdeesta versión**. Métricas69,98%JVM/89,08%combinada pertenecen alcortepreLAN; códigoactual añadido no tiene cobertura agregada medida.
- Checks de alcance deIP/rutas delhelper ysaludHTTPPC/teléfono correctos, sin escribir recorridos. LauncherPSvalidado sintácticamente; elarranqueintegral trasrebootPCno se ha ejecutado.

Persisten pendientes: firmaAPKrelease/destinoLANfinal compatible, arranquebackendreproducible paraeldía, revisión académica/nativa (elprimerrecorridofísicoetapas/escriturasyaquedóconfirmado) ydeclarar dependenciaPCanteeldocente. No se promete disponibilidad autónomafueradered. CambiosLANsonlocalessincommit/pushposterior, no autorizaciónparapublicarlosautomáticamente.
