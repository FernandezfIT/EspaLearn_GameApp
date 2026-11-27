# Verificación independiente — lote 02

26/11/2026. Desarrollo editorial, no lección ni evaluación del alumno. Dos consultas independientes al agente researcher contrastaron diez alimentos y diez animales mediante llamadas efectivas web_search/web_fetch; un seguimiento resolvió los casos pez/oveja. Es verificación asistida por IA, no intervención de dos revisores humanos. No se activó contenido en la demo.

## Alcance y procedencia

Se leyeron las entradas DLE y respuestas TDK de las URLs conservadas por ficha en `lote-02-v1.json`, siguiendo remisiones. Las frases son paráfrasis editoriales breves de hechos respaldados por esas fuentes, no traducciones generadas por Groq ni copias extensas de definiciones. El cotejo de sentidos monolingües y los apoyos adicionales indicados abajo no equivale a traducción certificada o validación por hablantes nativos.

| Español y sentido | Apoyo turco elegido | Hecho editorial retenido |
|---|---|---|
| Uva, fruto | Üzüm | Fruto de la vid. |
| Sandía, fruto | Karpuz | Pulpa dulce y aguanosa. |
| Fresa, fruto | Çilek | Fruto fragante. |
| Cereza, fruto | Kiraz | Pulpa jugosa. |
| Piña, fruto tropical | Ananas | Termina en un penacho de hojas. |
| Kiwi, fruto, no ave | Kivi | Piel ligeramente vellosa. |
| Durazno, fruto; uso Chile | Şeftali | Surco longitudinal. |
| Palta, fruto; uso Chile | Avokado | Fruto del palto. |
| Pepino, fruto alimentario | Salatalık | Fruto comestible. |
| Brócoli, hortaliza | Brokoli | Variedad de col. |
| Perro | Köpek | Buen olfato. |
| Gato | Kedi | Lengua áspera. |
| Conejo | Tavşan | Orejas largas. |
| Ratón, no rata | Fare | Cola larga. |
| Vaca, no buey/búfalo | İnek | Hembra del toro. |
| Caballo, animal, no ajedrez | At | Patas largas. |
| Oveja, sentido femenino | Dişi koyun | Tiene lana. |
| Cerdo | Domuz | Patas cortas. |
| Pez, animal vivo, no alimento | Balık | Animal acuático. |
| Pato | Ördek | Ave acuática. |

Los hechos genéricos de especie no son garantías sobre cada individuo, ni instrucciones para evaluar dibujos o capacidades del jugador. Las alternativas son otros nombres de este inventario; su idoneidad didáctica no ha sido validada.

## Remisiones, discrepancias y resolución

- **Gallina se retiró antes de incorporar:** OpenMoji 1F414 está etiquetado chicken y su descripción admite hen/rooster. No se presentó como hembra inequívoca. Se sustituyó por pez/1F41F, con DLE pez y TDK balık abiertos en el seguimiento.
- **Oveja:** koyun no es exclusivamente femenino. Se usa **Dişi koyun**, composición de dişi+koyun respaldada por las entradas individuales, no una entrada independiente inventada. DLE distingue sentido general y femenino; OpenMoji 1F411 es ewe, separado de ram.
- **Conejo:** TDK tavşan mezcla Lepus y una clasificación como roedor que no se traslada a las fichas. Se siguió `ada tavşanı` (Oryctolagus cuniculus) y se corroboró el uso de tavşan para ese animal en la directriz de Pamukkale Üniversitesi y el apoyo bilingüe Sesli Sözlük. Se retuvo sólo el hecho de las orejas largas, respaldado por DLE.
- **Ratón:** se contrastó fare/Mus con sıçan/Rattus; no se sustituyó por rata. **Vaca:** inek se distinguió de öküz (macho castrado) y manda (búfalo). **Caballo:** At es el sustantivo animal, no el imperativo de atmak ni la acepción ajedrecística.
- **Piña:** TDK llama árbol a la planta; no se incorpora esa caracterización. La Secretaría de Agricultura mexicana la describe como hierba perenne. Se selecciona la acepción de fruto tropical, no cono de conífera.
- **Palta:** el cotejo botánico adicional resuelve Persea gratissima como sinónimo de Persea americana; no se necesita enseñar taxonomía científica en la carta.
- **Durazno:** se siguieron DLE durazno/duraznero/melocotón/melocotonero/pérsico y Diccionario de americanismos; se retiene el fruto del uso chileno, no un árbol ni una variedad particular por defecto.
- **Kiwi:** se siguió la entrada homónima turca del fruto, no la del ave. **Pepino:** salatalık remite a hıyar en TDK. **Brócoli:** se abrió también brécol.

Fuentes adicionales abiertas por los investigadores:

- https://www.asale.org/damer/durazno
- https://dle.rae.es/vid ; https://dle.rae.es/cerezo ; https://dle.rae.es/palto ; https://dle.rae.es/aguacate
- https://dle.rae.es/melocot%C3%B3n ; https://dle.rae.es/melocotonero ; https://dle.rae.es/duraznero ; https://dle.rae.es/p%C3%A9rsico
- https://sozluk.gov.tr/gts?ara=h%C4%B1yar ; https://dle.rae.es/br%C3%A9col
- https://sozluk.gov.tr/gts?ara=di%C5%9Fi ; https://sozluk.gov.tr/gts?ara=ko%C3%A7
- https://sozluk.gov.tr/gts?ara=ada%20tav%C5%9Fan%C4%B1
- https://www.pau.edu.tr/hadek/tr/sayfa/hadyek-yonergesi
- https://www.seslisozluk.net/rabbit-nedir-ne-demek/
- https://sozluk.gov.tr/gts?ara=s%C4%B1%C3%A7an ; https://sozluk.gov.tr/gts?ara=%C3%B6k%C3%BCz ; https://sozluk.gov.tr/gts?ara=manda
- https://www.gob.mx/agricultura/articulos/tropical-y-deliciosa-pina
- https://api.gbif.org/v1/species/match?name=Persea%20gratissima
- https://simbio.mma.gob.cl/Especies/Details/7522

Cambridge devolvió 403 en consultas complementarias: no se presenta como fuente leída. No se necesita afirmar exclusividad semántica o frecuencia de uso de los equivalentes fuera de estos sentidos.

## Arte

Las veinte identidades se verificaron documentalmente en fichas oficiales OpenMoji y metadatos de 17.0.0, commit `f9fc506a3f913be9897ab0181d611d4c910a4104`. Mapa por código en `openmoji-lote02-manifest.json`, con URL inmutable de cada PNG, autor y SHA-256. La revisión de researcher fue documental. Después, el agente principal abrió e inspeccionó las dos láminas de los veinte PNG descargados: [alimentos](../docs/evidencia/catalogo-lote02-alimentos.png) y [animales](../docs/evidencia/catalogo-lote02-animales.png). Son composición documental con rótulos; los PNG originales de la app no llevan esos rótulos. Se comprobó técnicamente correspondencia de siluetas y ausencia de etiquetas incrustadas, no reconocimiento por niños. No atribuir a researcher ni a Felipe esta inspección visual. La instrumentación posterior decodificó y mostró las treinta imágenes registradas en Android.

Fuente de códigos/metadatos: https://raw.githubusercontent.com/hfg-gmuend/openmoji/f9fc506a3f913be9897ab0181d611d4c910a4104/data/openmoji.csv y fichas https://openmoji.org/library/emoji-{código}/.

Los originales gráficos conservan CC BY-SA 4.0, sin edición artística; licencia completa y atribuciones en la app. Las figuras de racimos o pares representan la misma clase de fruto: no se inventa una especie por diferencia de número.

## Límites

No se validó reconocimiento por niños, uso por hablantes nativos, eficacia pedagógica, traducción certificada ni los 120 candidatos aún restantes del objetivo de 150. No se cambió la demo, su mapa o historial. No usar el número de pruebas automáticas para afirmar revisión factual o cobertura de lógica móvil.
