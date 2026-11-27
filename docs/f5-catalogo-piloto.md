# F5 — piloto editorial y arte local

**Informe histórico del piloto de diez.** Después se instaló la demo del mapa V9 y se amplió el inventario a [30 de 150](f5-catalogo-lote02.md), sin activar palabras nuevas. Los resultados y la descripción de la APK de demo que siguen corresponden al corte inicial; no describen la última compilación. El validador actual agrega los lotes declarados en `contenido/inventario-v1.json`.

26/11/2026. Felipe confirmó que la prueba de repaso indicada funciona y pidió continuar. Este bloque prepara diez fichas y su soporte gráfico; **no activa diez palabras en MySQL ni completa F5**.

## Entrega concreta

- [Inventario versionado](../contenido/catalogo-piloto-v1.json): diez sustantivos alimentarios con español, apoyo turco, dos opciones, respuesta por ID, refuerzo editorial y referencias.
- [Verificación independiente y límites](../contenido/VERIFICACION-PILOTO.md): sentidos cotejados DLE/TDK, hechos editoriales, discrepancia naranja/mandarina y licencia. No es validación pedagógica.
- [Manifiesto gráfico](../contenido/openmoji-manifest.json): diez PNG OpenMoji 17.0.0 del commit fijo, autores, procedencia, tamaños y SHA-256. Originales en `app/src/main/res/drawable-nodpi/`, sin ediciones artísticas.
- Registro Android `IlustracionOpenMojiUi` y renderizado con imágenes locales. Claves nuevas `openmoji_*`; se conservan las claves y los dibujos Canvas de la demo actual.
- Créditos y licencia completa empaquetados en `res/raw`, consultables desde Inicio/Resumen sin servidor ni conexión.
- `scripts/validar_catalogo.py`: controles offline de estructura, respuestas, fuentes registradas, revisión registrada, PNG, hashes, licencia, créditos y mapping. No descarga, aplica migraciones ni verifica semántica automáticamente.

| Español | Apoyo turco | Código gráfico |
|---|---|---|
| Pan | Ekmek | 1F35E |
| Manzana | Elma | 1F34E |
| Pera | Armut | 1F350 |
| Plátano | Muz | 1F34C |
| Limón | Limon | 1F34B |
| Mandarina | Mandalina | 1F34A |
| Zanahoria | Havuç | 1F955 |
| Tomate | Domates | 1F345 |
| Papa | Patates | 1F954 |
| Queso | Peynir | 1F9C0 |

Los primeros tres IDs ya existían en la demo: son diez fichas revisadas del piloto, **no diez palabras nuevas añadidas al servidor**. Naranja se retiró del candidato porque `1F34A` representa una mandarina; no basta la similitud gráfica para cambiar la identidad del fruto.

## Comprobaciones ejecutadas

```bash
python scripts/validar_catalogo.py
python -m unittest discover -s scripts -p 'test_*.py' -v
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

- 21 pruebas Python aprobadas. Cubren IDs/campos/opciones, respuesta incorrecta, evidencia ausente, revisión pendiente, NFC, ruta fuera del proyecto, alteración de PNG/hash, origen mutable, mapping, licencia y bloqueo de publicación incompleta.
- 162 unitarias Android aprobadas, sin fallos/errores/omitidas; XML inspeccionados.
- Compilación debug y APK de instrumentación correctas.
- Lint: 0 errores y 24 advertencias; incluye avisos de versiones disponibles. No se actualizaron dependencias. La advertencia nueva del acceso a Resources mediante Context se corrigió usando LocalResources.
- 14 instrumentadas aprobadas en `emulator-5556`, incluyendo decodificación/presentación de los diez PNG y apertura/cierre de créditos/licencia sin backend. Se repitió también la regresión completa de recorrido normal, repaso y descarte contra Spring/MySQL aislados y Groq apagado.
- PNG abiertos e inspeccionados técnicamente en una lámina local. No se atribuye a Felipe revisión de las diez imágenes ni aprobación pedagógica.

La instrumentación usó la misma infraestructura aislada documentada en [repaso](f5-repaso.md); log de este bloque en `%LOCALAPPDATA%/EspaLearn/pruebas-f5/instrumentacion-piloto.log`. No se cambió ni recompiló el backend en este bloque; su última evidencia sigue en el documento de repaso.

Para comprobar que el piloto no es publicable:

```bash
python scripts/validar_catalogo.py --publicable
```

En este corte de diez, terminaba con código 1 por faltar entradas hasta 150 y no formar lotes completos de tres. Desde la ampliación a treinta, el mismo comando carga el inventario acumulado y rechaza por no alcanzar 150, no por divisibilidad. Ambos rechazos tienen pruebas específicas. El script no produce SQL ni activa nada aunque termine correctamente.

## Qué se conserva y qué falta

- La demo de Felipe sigue en `prueba-3-v1`, con su APK F5 de repaso previamente instalada. **No se volvió a instalar esta compilación con arte/créditos ni se tocaron sus datos**, Spring 8080 o MySQL. Los gráficos nuevos se comprobaron sólo en el emulador de pruebas.
- No se editaron V2/V5 ni migraciones ya aplicadas. El futuro catálogo necesita una versión nueva y migración aditiva; no renombrar silenciosamente la demo o alterar sus instantáneas.
- Faltan 140 fichas para el objetivo de 150, correspondencia gráfica y evidencia por cada una; después, importación compatible, recorridos sucesivos sin repetición y 150/150 → repaso.
- Sigue pendiente medir cobertura de lógica móvil con denominador explícito. 162 pruebas no significan 80% de cobertura.
- El tiempo editorial integral no se cronometró; no extrapolar automáticamente la viabilidad de 150 a partir del tiempo de ejecución de un validador.
- No hubo llamadas a Groq real, commit/push, firma o despliegue.
