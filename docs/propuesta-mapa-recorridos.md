# Propuesta — mapa de recorridos EspaLearn

26/11/2026. Felipe pide proponer la presentación de los bloques de tres palabras como un mapa de progresión inspirado en Candy Crush **antes de continuar la ampliación del catálogo**.

Estado actualizado 26/11/2026: Felipe aprobó el aspecto de la maqueta y pidió continuar. **Sorteo al comenzar confirmado; primer bloque backend implementado**, con [contrato de mapa e historial](contrato-mapa-v1.md). La [pantalla Android ya está integrada y probada en aislamiento](mapa-android.md); ya se instaló en la demo personal junto al servidor V9, con autorización y respaldo. Inicio fue inspeccionado; todavía falta la prueba manual de Felipe.

## Unidad del mapa

- Un nodo representa un recorrido NORMAL de tres palabras, con las mismas tres etapas: Descubrir, Con apoyo, Menos apoyo.
- Con 150 palabras, el camino normal tiene 50 nodos; no 150 nodos ni uno por etapa.
- Los nodos futuros tienen número y estado, pero no palabras asignadas. La selección se hace al comenzar, persiste en el servidor y no cambia al consultar o reabrir.
- El mapa no constituye una lista de tríos prefijados, una selección temática ni una escala de dificultad.

## Presentación propuesta

Mapa vertical serpenteante, avance visual hacia arriba, aproximadamente 4–6 nodos visibles. Al entrar se sitúa cerca del bloque actual. Cabecera compacta con avatar/perfil y palabras recorridas; acción principal accesible para comenzar/continuar el bloque pendiente.

| Estado | Presentación candidata | Acción propuesta |
|---|---|---|
| Completado | Número y marca de confirmación | Consultar palabras/resumen del recorrido guardado; no volver a sortear. |
| En curso | Nodo destacado, avatar y aro de tres segmentos | Retomar la etapa pendiente. |
| Siguiente disponible | Número y acción Comenzar | Preparar y confirmar inicio del recorrido antes de abrir sesión. |
| Futuro | Número, candado y condición de acceso | Informar qué bloque falta; no ejecutar POST ni asignar palabras. |

El aro se completa por etapas confirmadas, no por aciertos. Número, icono y texto acompañan al color; no depender sólo de éste. Estilo y recursos propios/OpenMoji con atribución, no copias de personajes, mapas ni arte de Candy Crush.

Tocar el bloque actual abriría una ficha inferior con las tres ilustraciones ya asignadas, estado de las etapas y botón de continuación. Antes de iniciar un bloque todavía sin asignación, no mostrar tres palabras ficticias como si ya estuvieran reservadas.

## Reglas que se conservan

- Sólo un recorrido activo; mismo lote durante las tres etapas y cierre confirmado por servidor, sin nota mínima.
- Volver conserva el activo. Descartar incompleto no completa un nodo ni desbloquea el siguiente; la misma posición queda disponible para un inicio nuevo con nueva solicitud.
- Un timeout no crea otro bloque ni desplaza al usuario al nodo siguiente: se conserva la reconciliación/idempotencia de F4 y el tipo NORMAL/REPASO de F5.
- Completados conservan palabras/etapas/feedback. La propuesta no habilita repetirlos antes de agotar el catálogo; la consulta del resumen no es una generación ni un repaso.
- Tras 150/150, Repaso libre fuera del camino normal, no nodo 51 ni cobertura adicional. Un repaso activo debe seguir siendo retomable y descartable sin alterar los 50 nodos normales.
- Sin vidas, energía, timers, estrellas de rendimiento, nuevos logros, puntuación ni prueba de dominio del vocabulario.
- Un fallo de lectura no se representa como catálogo vacío, reinicio del mapa o disponibilidad confirmada. El servidor sigue siendo la autoridad.

## Trabajo técnico — backend y Android verificados, demo pendiente

Además del inicio/consulta por ID existentes, el servidor ahora expone GET de mapa con nodos ligados a recorridos reales, palabras, etapas y activo. El contrato proyecta historia por versión y utiliza orden persistido; no reconstruye identidad únicamente desde `completadasUnicas / 3` ni numera descartes/repasos como nuevos nodos normales. Android ya consume ese contrato como instantánea y conserva errores de lectura sin inventar un mapa vacío.

La transición desde la demo de tres al catálogo definitivo debe resolver explícitamente el historial previo y su correspondencia con la versión del mapa; no borrar el perfil/progreso ni inventar bloques completados para que cuadre una imagen. El contrato implementado reutiliza tríos históricos completos y rechaza solapamientos parciales; V9 fija el orden normal persistido. Ensayo real V8→V9 sobre un clon aprobado, sin migrar la demo original. Detalle en el contrato enlazado arriba.

## Maqueta preparada y aprobada visualmente

Felipe autorizó avanzar con la maqueta. Se creó [un prototipo HTML navegable](maquetas/mapa-recorridos.html), independiente de la app, con mapa y ficha inferior. [Instrucciones, captura y límites](maquetas/README.md). 24 comprobaciones de navegador aprobadas y capturas inspeccionadas; no verifica integración Android/backend.

Escenas ficticias en curso/disponible/completado, sin peticiones ni persistencia. La acción de inicio usa un trío de ejemplo en memoria: NO implementa ni sustituye el sorteo real elegido para la app. La demo real sigue teniendo tres palabras y no se modificó. Felipe aprobó después el aspecto y pidió avanzar: contrato/backend e integración Android verificados; demo actualizada coordinadamente a V9 con datos conservados; siguiente paso, prueba manual de Felipe.

La ampliación editorial queda pendiente durante esta revisión, no cancelada: hay diez fichas preparadas y faltan 140, además de integración aditiva y cobertura. Ver [piloto](f5-catalogo-piloto.md) y [repaso](f5-repaso.md). La propuesta y su maqueta no modifican el código Android/backend, instalación, base de datos, Git de escritura ni despliegue.
