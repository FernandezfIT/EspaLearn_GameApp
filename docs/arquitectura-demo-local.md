# Arquitectura de demostración — servidor local

## Decisión de Felipe · 27/11/2026

Por ahora se utiliza su computador como servidor de EspaLearn y **un teléfono físico conectado a la red local**, elegido expresamente por Felipe. **No se desplegará en AWS/Azure ni se contratarán recursos.** La nube se explica en la presentación como evolución futura, no como infraestructura ya implementada. Esta decisión sustituye la comparación previa de alojamiento académico.

**Operación actual:** el [README principal](../README.md) es el instructivo de despliegue replicable. [Iniciador del PC](iniciador-local.md) con selección GroqON/OFF sin editar código, clave oculta y direcciones del operador; no presupone el equipo/red de Felipe. [Primer recorrido físico completo](operatividad-lan-telefono.md) confirmado:3/150 y1/50, conGroqOFF en la instancia actual. APKdemoLocal compatible instalada, firma release final pendiente. La transición al nuevo iniciador ya se realizó con autorización/respaldo, mismas tablas/12lecturasHTTP yMySQLsinreiniciar; modoactualGroqOFF.

## Demostración local

```text
Android → API Spring en el PC de Felipe → MySQL persistente en Docker
                         └─ Groq opcional, desde el backend
```

El teléfono usa IPdelPC:8081 a través del acceso limitado → Spring127.0.0.1:8080 → MySQL127.0.0.1:3307. La IP se cambia enapp; puede usarse router propio o hotspot. El debug del emulador conserva `http://10.0.2.2:8080/`, que no sirve en el teléfono. Estar en la misma Wi-Fi no garantiza conectividad por aislamiento de clientes; las IPs y reglas son específicas de la red controlada elegida, no se abre Internet.

El PC, Spring y MySQL deben estar encendidos y accesibles durante el uso. La APK no funciona de forma independiente desde cualquier red ni se vuelve completamente offline por estar firmada. Esta limitación debe declararse en la entrega y coordinarse con el docente; no consta aceptación docente del cambio.

Groq permaneceOFF tras la prueba real autorizada. Su alternativa no elimina la dependencia de la API propia para confirmar progreso. No se habilita ni se repite generación con esta decisión.

## Nube — propuesta futura para la presentación

```text
Android → HTTPS/API protegida en nube → MySQL privado y persistente
                         └─ Groq opcional, secreto sólo en servidor
```

Se explicarán endpointestable, acceso protegido, arranque/reinicio automático, persistencia, respaldos y periodo/coste de disponibilidad. No se afirma que exista despliegue, SLA o alojamiento permanente. No hay proveedor seleccionado.

## Pendiente antes de preparar el entregable

1. Teléfono físico/hotspot confirmados yconexiónconfigurable/mapa/reaperturaverificados; respaldos yactualizacióncompatiblehechos, sinborrarperfil. Primer flujo completo de etapas/escriturasenelfísicoya confirmado. No usar elalias10.0.2.2enel teléfono niabrirInternet.
2. Configurar el destino real de la APK de entrega: release aún usa `https://example.invalid/`, por tanto no está lista para entregar como aplicación conectada.
3. Preparar firma release y comprobación de uso tras otro arranque/red; traspaso actual e instructivo de arranque/prerrequisitos ya hechos, sin credenciales en GitHub/APK.

No se modifica catálogoV11/150/50, perfil, historial, presupuesto ni firma por este documento. El refuerzo de tests/cobertura sigue aplazado por petición del usuario, no marcado como cumplido.
