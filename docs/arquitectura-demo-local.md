# Arquitectura de demostración — servidor local

## Decisión de Felipe · 27/11/2026

Por ahora se utiliza su computador como servidor de EspaLearn y **un teléfono físico conectado a la red local**, elegido expresamente por Felipe. **No se desplegará en AWS/Azure ni se contratarán recursos.** La nube se explica en la presentación como evolución futura, no como infraestructura ya implementada. Esta decisión sustituye la comparación previa de alojamiento académico.

## Demostración local

```text
Android → API Spring en el PC de Felipe → MySQL persistente en Docker
                         └─ Groq opcional, desde el backend
```

La configuración de demo documentada usa emulador y `http://10.0.2.2:8080/`, con Spring en loopback127.0.0.1. Ese alias es del emulador, no una dirección utilizable tal cual por un teléfono físico. Si se elige un equipo físico, hay que preparar y comprobar conectividad hacia el PC, URL permitida y acceso de red/firewall adecuados; **no se han abierto puertos ni cambiado la configuración por registrar esta decisión**. Estar en la misma Wi-Fi no garantiza acceso entre dispositivos.

El PC, Spring y MySQL deben estar encendidos y accesibles durante el uso. La APK no funciona de forma independiente desde cualquier red ni se vuelve completamente offline por estar firmada. Esta limitación debe declararse en la entrega y coordinarse con el docente; no consta aceptación docente del cambio.

Groq permaneceOFF tras la prueba real autorizada. Su alternativa no elimina la dependencia de la API propia para confirmar progreso. No se habilita ni se repite generación con esta decisión.

## Nube — propuesta futura para la presentación

```text
Android → HTTPS/API protegida en nube → MySQL privado y persistente
                         └─ Groq opcional, secreto sólo en servidor
```

Se explicarán endpointestable, acceso protegido, arranque/reinicio automático, persistencia, respaldos y periodo/coste de disponibilidad. No se afirma que exista despliegue, SLA o alojamiento permanente. No hay proveedor seleccionado.

## Pendiente antes de preparar el entregable

1. Teléfono físico confirmado. Preparar y verificar acceso a la dirección LAN del PC y configuración local correspondiente, sin abrir acceso a Internet. No usar el alias10.0.2.2enel teléfono. Revisar instalación/firma existente y respaldos antes de instalar; no desinstalar ni borrar perfil automáticamente.
2. Configurar el destino real de la APK de entrega: release aún usa `https://example.invalid/`, por tanto no está lista para entregar como aplicación conectada.
3. Preparar firma release y documentación de arranque/prerrequisitos, sin credenciales en GitHub/APK.

No se modifica catálogoV11/150/50, perfil, historial, presupuesto ni firma por este documento. El refuerzo de tests/cobertura sigue aplazado por petición del usuario, no marcado como cumplido.
