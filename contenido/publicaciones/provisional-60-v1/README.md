# Entrada congelada de V10 — provisional-60-v1

Instantánea del inventario editorial y arte de sesenta fichas utilizados para generar y aplicar `V10__catalogo_provisional_sesenta.sql`, el 26/11/2026 con autorización de Felipe. `catalogo.json` y `arte.json` no se actualizan al añadir fichas nuevas o cambiar el estado del índice editorial.

El campo `estado` de esta instantánea describe el instante de generación, anterior a la activación; **no es el estado vivo de la demo**. La activación actual se declara en `contenido/inventario-v1.json` y en `docs/integracion-catalogo60.md`. Los módulos editoriales originales conservan también sus metadatos de revisión histórica.

El generador `scripts/generar_catalogo_demo.py --provisional-60 --check` usa estos dos archivos para comprobar el SQL retenido. No regenerar ni editar una migración aplicada. La huella canónica del comentario SQL corresponde exactamente a esta entrada congelada, no al índice mutable del trabajo editorial futuro.

Es una demo explícitamente provisional de sesenta, no la publicación final de150. `validar_catalogo.py --publicable` sigue exigiendo150. Las referencias léxicas, los límites de revisión y la atribución gráfica continúan vigentes; no se incorpora validación nativa o pedagógica por publicar una instantánea.
