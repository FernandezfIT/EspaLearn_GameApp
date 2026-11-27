# Entrada congelada — catálogo completo150 / V11

26/11/2026. `catalogo.json` y `arte.json` conservan exactamente las150fichas/recursos revisados utilizados para generar `V11__catalogo_ciento_cincuenta.sql`. No editar estas entradas ni V11 al modificar el índice de trabajo futuro: otra revisión requiere otra versión/migración.

Los metadatos `estado` de la instantánea pertenecen al instante de generación, anterior a la activación; no describen la disponibilidad viva de la demo. La activación actual está en `contenido/inventario-v1.json` y [la evidencia de integración](../../../docs/integracion-catalogo150.md).

`python scripts/generar_catalogo_150.py --check` reproduce el SQL desde estos archivos, no desde el estado mutable del inventario. `--escribir` es opt-in y sólo crea una migración nueva o confirma una existente idéntica; rechaza sobrescribir una distinta. No conecta a MySQL.

El catálogo150completo se habilita sólo en perfil demo. Haber pasado el control offline no equivale a traducción certificada, revisión nativa/pedagógica, progreso del jugador o publicación remota. Fuentes/atribuciones/limitaciones retenidas en las cinco verificaciones del inventario. La publicación provisional60/V10 se conserva sin cambios.
