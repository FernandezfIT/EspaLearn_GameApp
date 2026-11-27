# Verificación independiente — lote 03

26/11/2026. Treinta fichas adicionales de objetos cotidianos, escuela, juego y ropa. Desarrollo editorial, no lección/evaluación ni prueba de dominio del alumno. Inventario acumulado previsto: 60/150, todavía no activado en MySQL.

## Método y alcance real

Tres consultas independientes al agente researcher leyeron las definiciones originales DLE RAE/ASALE y las respuestas oficiales TDK, siguiendo remisiones, además de fichas OpenMoji y metadatos del commit fijo. Tres seguimientos resolvieron bufanda/libro, vestido/cuaderno y sobre. Es verificación asistida por IA, no revisión de seis personas ni traducción certificada. No se midió frecuencia de uso ni reconocimiento pedagógico/nativo.

Las URLs DLE/TDK efectivamente abiertas se conservan por ficha en `lote-03-v1.json`; las frases son paráfrasis editoriales de esos sentidos, no datos generados por Groq ni deducciones del dibujo. Los límites y cambios quedan aquí retenidos. No usar etiquetas de revisión para afirmar que una suite automática demuestra corrección lingüística.

| Español, sentido seleccionado | Apoyo turco | Código final |
|---|---|---|
| Llave para cerradura | Anahtar | 1F511 |
| Puerta, panel de acceso | Kapı | 1F6AA |
| Ventana, abertura/elemento de iluminación | Pencere | 1FA9F |
| Silla, asiento con respaldo | Sandalye | 1FA91 |
| Cama, mueble | Yatak | 1F6CF |
| Espejo, superficie reflectante | Ayna | 1FA9E |
| Escoba manual | Süpürge | 1F9F9 |
| Cesta, recipiente | Sepet | 1F9FA |
| Jabón, producto de lavado | Sabun | 1F9FC |
| Esponja, utensilio de limpieza | Sünger | 1F9FD |
| Gafas, anteojos | Gözlük | 1F453 |
| Tijeras, instrumento cortante | Makas | 2702 |
| Cuchara, utensilio con mango | Kaşık | 1F944 |
| Biberón, botella con tetina | Biberon | 1F37C |
| Pelota para jugar | Top | 26BD |
| Globo, juguete inflable | Balon | 1F388 |
| Regla, instrumento para trazar | Cetvel | 1F4CF |
| Lápiz, sentido de grafito | Kurşun kalem | 270F |
| Libro físico encuadernado | Kitap | 1F4D6 |
| Sobre, envoltura para cartas | Zarf | 2709 |
| Bufanda para el cuello | Atkı | 1F9E3 |
| Campana con badajo | Çan | 1F514 |
| Linterna eléctrica portátil | El feneri | 1F526 |
| Imán, objeto magnético | Mıknatıs | 1F9F2 |
| Paraguas | Şemsiye | 2602 |
| Sombrero con copa y ala | Şapka | 1F3A9 |
| Zapato, calzado bajo | Ayakkabı | 1F45E |
| Calcetín | Çorap | 1F9E6 |
| Pantalón | Pantolon | 1F456 |
| Vestido, prenda de una pieza acabada en falda | Elbise | 1F457 |

Las frases se refieren a estos sentidos materiales y a rasgos genéricos, no a todos los usos homónimos ni a cada individuo/variante imaginable. Las dos opciones son otros nombres del inventario; su utilidad didáctica no está validada.

## Reservas y discrepancias resueltas

- **Mochila:** se verificó el uso de sırt çantası mediante apoyo institucional y definición secundaria, pero la consulta del compuesto en TDK devolvió Sonuç bulunamadı. Se reserva fuera de esta tanda, no se declara falsa la equivalencia ni que exista una entrada TDK completa. Se sustituyó por bufanda/atkı, con entrada TDK y remisión kaşkol abiertas.
- **Camiseta:** metadata OpenMoji 1F455 declara t-shirt, pero el PNG exacto observado tiene cuello y botones. Se descartó para evitar una correspondencia visual discutible. Se usa vestido/1F457, con cotejo nuevo DLE vestido 1.b y TDK elbise 2. No se transforma el sentido amplio de elbise/giysi (ropa) en definición específica ni se enseña exclusividad por sexo. Frase: «El vestido es una prenda de una pieza terminada en falda».
- **Cuaderno:** tanto 1F4D3 como la alternativa 1F4D4 conservan NOTE/NOTES visibles en inglés. No basta el nombre notebook with decorative cover para afirmar ausencia de texto. Se reservó el concepto en esta tanda, sin negar cuaderno/defter. Se reemplazó por sobre/2709, cotejado por separado DLE sobre² 1.a y TDK zarf 1. Se excluye la preposición española y los otros sentidos turcos de recipiente/funda.
- Los tres reemplazos son decisiones editoriales antes de emitir las fichas, no cambios silenciosos de IDs ya usados en la demo. Los recursos rechazados se conservaron fuera del repositorio en la carpeta local de pruebas; no se empaquetan.
- **Esponja:** se seleccionó el utensilio natural/sintético para limpiar, no el animal. **Escoba:** se excluyó la acepción eléctrica de süpürge.
- **Gafas/tijeras:** DLE gafa/tijera respaldan el plural con ese significado; no se seleccionan gafas de buceo.
- **Pelota/globo:** top es el objeto de juego y balon el juguete inflable por contexto. La pelota de fútbol es una instancia del nombre general, no su única clase.
- **Regla:** instrumento, no norma. **Lápiz:** kurşun kalem, no el genérico kalem. El apoyo precisa grafito y no agota todas las clases de lápices pigmentados.
- **Libro:** «El libro tiene hojas encuadernadas» se verificó nuevamente en DLE; no se exige un número de hojas ni se extrapola al libro electrónico.
- **Imán:** se conserva sólo la atracción del hierro respaldada por fuentes; no se afirma que atraiga todos los metales ni que produzca rayos. El rayo del icono es un símbolo gráfico.
- **Sombrero/zapato/calcetín/pantalón:** top hat, man's shoe, socks y jeans son ejemplos/subtipos visuales. No se afirma que todo sombrero sea de copa, que el zapato sea exclusivamente masculino ni que todo pantalón sea vaquero. Şapka/ayakkabı/çorap son apoyos compatibles, no coincidencias de extensión universal.

## Fuentes y remisiones adicionales abiertas

Además de las fuentes por ficha del JSON:

- https://sozluk.gov.tr/gts?ara=elektrikli%20s%C3%BCp%C3%BCrge ; https://sozluk.gov.tr/gts?ara=s%C3%BCp%C3%BCrmek
- https://dle.rae.es/anteojo ; https://dle.rae.es/bal%C3%B3n ; https://dle.rae.es/tetina
- https://sozluk.gov.tr/gts?ara=kalem ; https://sozluk.gov.tr/gts?ara=emzik
- https://dle.rae.es/bufanda ; https://sozluk.gov.tr/gts?ara=atk%C4%B1 ; https://sozluk.gov.tr/gts?ara=ka%C5%9Fkol
- https://dle.rae.es/badajo ; https://sozluk.gov.tr/gts?ara=kampana
- https://sozluk.gov.tr/gts?ara=elektrik%20feneri ; https://sozluk.gov.tr/gts?ara=fener
- https://sozluk.gov.tr/gts?ara=demirkapan ; https://sozluk.gov.tr/gts?ara=g%C3%BCncek
- https://sozluk.gov.tr/gts?ara=kapela ; https://sozluk.gov.tr/gts?ara=silindir ; https://sozluk.gov.tr/gts?ara=silindir%20%C5%9Fapka
- https://sozluk.gov.tr/gts?ara=pabu%C3%A7 ; https://sozluk.gov.tr/gts?ara=ba%C5%9Fmak ; https://sozluk.gov.tr/gts?ara=soket%20%C3%A7orap
- https://dle.rae.es/vestido ; https://sozluk.gov.tr/gts?ara=elbise ; https://sozluk.gov.tr/gts?ara=giysi
- https://dle.rae.es/sobre ; https://sozluk.gov.tr/gts?ara=zarf ; https://sozluk.gov.tr/gts?ara=k%C4%B1l%C4%B1f

Consultas de candidatos reservados, sin presentarlos como incluidos:

- https://sozluk.gov.tr/gts?ara=s%C4%B1rt%20%C3%A7antas%C4%B1 (sin entrada), https://sozluk.gov.tr/gts?ara=%C3%A7anta y https://sozluk.gov.tr/gts?ara=s%C4%B1rt
- https://tr.wiktionary.org/wiki/s%C4%B1rt_%C3%A7antas%C4%B1 y https://marmara1lcik.adalet.gov.tr/canta-ve-cuzdan-atolyesi
- https://dle.rae.es/cuaderno ; https://sozluk.gov.tr/gts?ara=defter ; https://openmoji.org/library/emoji-1F4D3/ ; https://openmoji.org/library/emoji-1F4D4/
- https://dle.rae.es/camiseta ; https://sozluk.gov.tr/gts?ara=ti%C5%9F%C3%B6rt ; https://openmoji.org/library/emoji-1F455/

Las entradas DLE de calcetín/bufanda requirieron HTML original para recuperar el cuerpo omitido por la extracción legible; no se sustituyeron por resultados de búsqueda.

## Arte exacto e inspección

Fuente oficial: OpenMoji 17.0.0, commit `f9fc506a3f913be9897ab0181d611d4c910a4104`.

- https://raw.githubusercontent.com/hfg-gmuend/openmoji/f9fc506a3f913be9897ab0181d611d4c910a4104/data/openmoji.csv
- https://raw.githubusercontent.com/hfg-gmuend/openmoji/f9fc506a3f913be9897ab0181d611d4c910a4104/data/openmoji.json
- https://raw.githubusercontent.com/hfg-gmuend/openmoji/f9fc506a3f913be9897ab0181d611d4c910a4104/package.json
- Fichas oficiales https://openmoji.org/library/emoji-{código}/. Los seguimientos abrieron particularmente 1F9E3, 1F457, 1F4D4 y 2709.

`openmoji-lote03-manifest.json` conserva código, autor, URL de cada PNG original 618×618, tamaño y SHA-256. Los investigadores verificaron documentalmente las identidades, no inspeccionaron los PNG. El agente principal sí abrió las láminas de los originales y las alternativas; de esa inspección resultaron las sustituciones descritas. Las láminas finales se enlazan desde `docs/f5-catalogo-lote03.md`. Sus rótulos son composición documental, no se incrustan en las imágenes de práctica.

Sin modificaciones artísticas a los PNG aceptados. CC BY-SA 4.0; autores, licencia y avisos distribuidos offline con la app. Ninguna afirmación de legibilidad/reconocimiento por niños, revisión manual de Felipe, eficacia pedagógica, traducción certificada ni 150 fichas completas.
