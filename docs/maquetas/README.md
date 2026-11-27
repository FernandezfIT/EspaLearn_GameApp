# Maqueta visual — mapa de recorridos

26/11/2026. Prototipo HTML independiente para revisar Inicio y la ficha inferior de un bloque. Felipe autorizó preparar la maqueta después de elegir **sorteo al comenzar cada nodo** y después aprobó su aspecto y pidió avanzar. El [backend](../contrato-mapa-v1.md) y la [pantalla Android](../mapa-android.md) ya están verificados en aislamiento y la demo personal se actualizó coordinadamente a V9 con datos conservados. Falta la prueba manual de Felipe. La captura siguiente sigue siendo sólo del prototipo HTML.

## Abrir y explorar

Abrir `mapa-recorridos.html` con doble clic en un navegador moderno. No necesita servidor ni instalar paquetes. Mantenerlo en esta carpeta del repositorio para que encuentre los PNG locales.

- **Bloque en curso:** escenario ficticio con dos bloques completados, 6/150 y bloque 3 con dos etapas confirmadas. Tocar el nodo o el botón inferior abre su ficha.
- **Próximo por comenzar:** bloque 3 sin palabras asignadas. Abrir la ficha no asigna nada; «Simular inicio» usa un trío fijo de ejemplo sólo en memoria. El sorteo real del servidor NO se implementa en la maqueta.
- **Catálogo completado:** representación ficticia de 50 nodos completados y 150/150; Repaso libre está fuera del camino. No contiene 150 palabras ni el historial de 50 recorridos: las fichas sin detalle lo indican.
- Los nodos futuros explican su bloqueo y no muestran palabras. Los completados del ejemplo permiten consultar; no habilitan repetición anticipada.
- Volver/cerrar/Escape conserva el estado ficticio de la escena. Cambiar la escena o recargar el HTML reinicia sólo ese ejemplo. Continuar no ejecuta tarjetas ni guarda etapas.
- En escritorio hay controles explicativos al lado del teléfono; en móvil, un selector sobre la maqueta. El mapa se puede desplazar y el bloque actual aparece cerca del centro al abrir.

![Mapa y ficha inferior con datos ficticios](mapa-y-ficha.png)

## Aislamiento

Sin fetch, localStorage, cookies de aplicación, llamadas a Android/Spring/MySQL/Groq ni lectura del perfil. CSP bloquea conexiones y recursos no declarados. Las imágenes se leen del repositorio local. Los enlaces de créditos a páginas externas sólo se abren si el usuario los pulsa.

No se instaló APK, reinició Spring/MySQL ni tocó el emulador de Felipe para preparar esta maqueta. La imagen anterior es una captura del navegador, **no de Android Studio**.

## Verificación reproducible

Desde la raíz del proyecto en Windows, con Node.js 24 y Edge instalado:

```bash
node scripts/probar_maqueta_mapa.mjs
```

`MAQUETA_BROWSER` permite indicar otro ejecutable Chromium compatible. El script usa un perfil temporal de navegador, CDP y APIs integradas de Node; no necesita npm ni utiliza el perfil personal. Al terminar cierra únicamente su navegador de pruebas y retira el perfil temporal.

24 comprobaciones aprobadas: 50 nodos/no51, cobertura del ejemplo, bloque visible al abrir, ficha con imágenes locales, anclaje inferior, estabilidad del trío, candados sin asignación, completados de consulta, inicio explícito, Escape, repaso sin inflación, créditos, ausencia de excepciones/peticiones HTTP y contención del diálogo/sin desbordamiento horizontal a 390×844, 360×640 y 844×390. Captura adicional de escritorio a 1280×980. El tutor inspeccionó las capturas del mapa y la ficha.

Informes y capturas individuales locales: `%LOCALAPPDATA%/EspaLearn/pruebas-mapa/`. Esto no verifica el historial real, persistencia, accesibilidad exhaustiva, gestos Android ni rendimiento del mapa Compose. No se repitieron las suites Android/backend: no cambió su código en este bloque.

## Arte y siguiente decisión

La composición de interfaz es propuesta de EspaLearn, sin arte de Candy Crush. PNG originales de OpenMoji 17.0.0, bajo CC BY-SA 4.0, tal cual y sin garantías: Miriam Vollmeier (pan), Liz Bravo (manzana, mandarina), Marius Schnabel (pera, plátano, limón, zanahoria, tomate, papa). Sin modificaciones artísticas de los PNG; se escalan al mostrarlos. Créditos consultables en el botón de información y en el panel lateral. [Licencia completa](../../app/src/main/res/raw/openmoji_license.txt) y [procedencia/huellas](../../contenido/openmoji-manifest.json). https://creativecommons.org/licenses/by-sa/4.0/

**Revisión visual aprobada por Felipe, 26/11/2026.** Contrato/backend e integración de la pantalla Android aprobada implementados y probados; demo actualizada coordinadamente; siguiente paso, prueba manual de Felipe. La selección de las palabras sigue siendo al iniciar, decisión ya confirmada. Conservar el historial y la transición desde la demo; no deducir identidad de bloques de un porcentaje. El catálogo de 140 fichas restantes y la cobertura siguen pendientes, no cancelados.

[Propuesta y reglas](../propuesta-mapa-recorridos.md).
