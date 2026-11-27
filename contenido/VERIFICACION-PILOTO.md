# Verificación independiente del piloto editorial

26/11/2026. Tarea de desarrollo de contenido, no lección ni evaluación del alumno. Dos consultas al agente researcher del proyecto, con llamadas efectivas web_search/web_fetch; el tutor inspeccionó después los diez PNG en una lámina conjunta. No sustituye revisión de un hablante/especialista ni prueba de comprensión infantil.

## Alcance y método

Se cotejaron sentidos españoles abiertos del DLE (RAE/ASALE) con sentidos turcos abiertos del Güncel Türkçe Sözlük (TDK). No es una traducción bilingüe directa certificada. Las consultas de Cambridge dieron evidencia de búsqueda complementaria, pero sus páginas devolvieron 403: NO se presentan como páginas leídas. Los textos de refuerzo son paráfrasis editoriales originales breves de las definiciones verificadas, no extractos extensos copiados ni contenido generado por Groq.

Las URLs de cada ficha se conservan en `catalogo-piloto-v1.json`.

| Sentido español | Turco | Hecho editorial respaldado | Precisión de sentido |
|---|---|---|---|
| Pan | Ekmek | Se elabora con masa de harina. | Alimento, no otra acepción. |
| Manzana | Elma | Fruto del manzano. | Fruta, no una manzana urbana. |
| Pera | Armut | Fruto del peral. | Fruta. |
| Plátano | Muz | Fruto comestible. | Banana, no árbol de sombra ni plátano macho. |
| Limón | Limon | Tiene pulpa ácida. | Fruto. |
| Mandarina | Mandalina | Fruto del mandarino. | Fruto, no naranja genérica. |
| Zanahoria | Havuç | La parte alimentaria es una raíz. | Raíz, no sólo la planta completa. |
| Tomate | Domates | Fruto comestible de la tomatera. | No imponer la oposición culinaria fruta/verdura. |
| Papa | Patates | Tubérculo comestible. | Uso Chile; no el pontífice. |
| Queso | Peynir | Se obtiene al cuajar leche y separar suero. | Alimento; no afirmar beneficios nutricionales. |

Complemento del uso chileno de papa, abierto por researcher: https://www.inia.cl/wp-content/uploads/2024/08/NVV22_Papas_Papa-para-consumo-cocida-Karu-INIA.pdf

## Discrepancia resuelta antes de incorporar

El candidato inicial «naranja / portakal» se retiró: OpenMoji `1F34A` se denomina `tangerine`. Se sustituyó por «mandarina / mandalina», no se reutilizó el dibujo como naranja. Seguimiento independiente abrió:

- https://dle.rae.es/mandar%C3%ADn (incluye la acepción mandarina).
- https://dle.rae.es/mandarino
- https://sozluk.gov.tr/gts?ara=mandalina
- https://openmoji.org/library/emoji-1F34A/
- https://www.ahdictionary.com/word/search.html?q=tangerine

La frase propuesta sobre gajos no se conservó para mandarina: las entradas DLE/TDK inspeccionadas no la respaldaban explícitamente. Se usó la relación fruto–árbol verificada. Tangerine es un tipo de mandarina; no significa que cualquier cítrico sea naranja.

## Arte y condiciones

OpenMoji 17.0.0, commit `f9fc506a3f913be9897ab0181d611d4c910a4104`. Metadatos oficiales y diez códigos comprobados independientemente. PNG `color/618x618` descargados por el tutor del commit fijo y conservados sin edición artística. Diez originales suman 89.258 bytes; no es el aumento exacto de APK ni una medición de RAM.

- Metadatos/autoría: https://raw.githubusercontent.com/hfg-gmuend/openmoji/17.0.0/data/openmoji.json
- Atribución y alcance gráfico: https://raw.githubusercontent.com/hfg-gmuend/openmoji/17.0.0/README.md
- Licencia completa: https://raw.githubusercontent.com/hfg-gmuend/openmoji/17.0.0/LICENSE.txt
- FAQ: https://raw.githubusercontent.com/hfg-gmuend/openmoji/17.0.0/FAQ.md
- Licencia: https://creativecommons.org/licenses/by-sa/4.0/
- Colecciones/adaptaciones: https://creativecommons.org/faq/#if-i-create-a-collection-that-includes-a-work-offered-under-a-cc-license-which-licenses-may-i-choose-for-the-collection

Los gráficos usan CC BY-SA 4.0, no la licencia LGPL del código OpenMoji. Se retienen autores, procedencia, aviso de ausencia de garantías y licencia completa. Créditos y licencia se incluyen en recursos raw y son consultables sin red desde Inicio/Resumen. No se atribuye esa licencia al código propio ni se promete revisión jurídica del paquete final.

`openmoji-manifest.json` registra archivos, autores, códigos, URL de origen inmutable, dimensiones y SHA-256. La comprobación de hash detecta cambios posteriores, pero no verifica por sí sola la semántica o la licencia.

## Límites conservados

- La revisión visual técnica comprobó las diez figuras abiertas: no acredita identificación inequívoca por niños, accesibilidad equivalente para personas ciegas ni aprobación de Felipe de cada imagen.
- Las alternativas usan otros nombres del mismo inventario; su idoneidad didáctica no ha sido validada.
- Estas diez fichas NO están activadas en MySQL. Un catálogo jugable debe conservar lotes completos de tres; no cambiar el contrato para activar diez.
- La demo `prueba-3-v1`, su historial y los dibujos Canvas anteriores no se modifican con este inventario. Las claves OpenMoji son nuevas.
- No se ha medido el tiempo editorial integral, cobertura móvil ni disponibilidad de ilustraciones para las 140 entradas restantes. No extrapolar coste/plazo ni dar por revisadas 150 por tener diez.
