# PropagatePDF

A Java library that builds PDF documents in code, without templates. You describe the content and
the library breaks lines and pages, repeats table headers and numbers the pages. PDF files are
written with [Apache PDFBox](https://pdfbox.apache.org).

It needs Java 21 and no framework. A starter for Spring Boot is available.

## Getting started

Install the library in your local Maven repository with `mvn install`, then add:

```xml
<dependency>
    <groupId>io.propagatepdf</groupId>
    <artifactId>propagatepdf-pdfbox</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

```java
Pdf.document()
    .title("Members")
    .addPage(page -> {
        page.header(header -> header.text("Members").fontSize(16).bold());
        page.footer(footer -> footer.text("Page {pageNumber} of {totalPages}").fontSize(8).alignRight());

        page.table(table -> {
            table.columns(columns -> columns.fixed(60).relative(1)).cellPadding(4);
            table.header(header -> {
                header.cell().text("Number").bold();
                header.cell().text("Name").bold();
            });
            table.body(body -> {
                for (var member : members) {
                    body.cell().text(member.number()).alignRight();
                    body.cell().text(member.name());
                }
            });
        });
    })
    .buildPdf(Path.of("members.pdf"));
```

`buildPdf` also takes an `OutputStream`, which it closes, and `toBytes()` returns the file.
A page added with `addPage` continues on as many sheets as its content needs.

All sizes are in points; 72 points are one inch. Pages are A4 with a margin of 36 points unless
you call `pageSize` and `margin` on the document or on a page.

## What a page can contain

| Method | Content |
| --- | --- |
| `text("…")` | A paragraph. `span("…")` adds text in another style to it. |
| `table(…)` | Rows and columns. Header rows repeat on every page. |
| `row(…)` | Blocks next to each other. |
| `column(…)` | Blocks below each other, with an optional background, border and padding. |
| `image(…)` | A PNG, JPEG, GIF, BMP or TIFF image. |
| `canvas(…)` | Shapes and text at exact positions, such as a chart. |
| `keepTogether(…)` | Content that moves to the next page rather than being split. |
| `spacer(…)`, `pageBreak()` | Room, or a new page. |

`page.header` and `page.footer` take the same content and appear on every sheet of the page.
`{pageNumber}` and `{totalPages}` work in any text except on a canvas.

### Text

```java
page.text("Revenue grew by ").span("14%").bold().span(" this quarter.").alignJustify();
```

Methods after `text` or `span` change that part only; alignment applies to the whole paragraph.

### Tables

```java
table.columns(columns -> columns.fixed(80).relative(2).relative(1))
    .cellPadding(4)
    .rowLines(0.5f, Color.GRAY_200)       // or grid(…) for lines around every cell
    .stripes(Color.fromHex("#f5f7f9"));
```

`header.cell(2)` spans two columns. A cell can hold text, an image or a `column` of other content.

### Images

```java
var logo = Image.of(Path.of("logo.png"));
page.image(logo).width(120);
page.image(photo).width(200).height(100).crop();
```

### Canvas

The origin is the top left corner, and `y` grows downwards. A canvas wider than its space shrinks.

```java
page.canvas(300, 100, canvas -> {
    canvas.rect(0, 40, 30, 60, Color.fromHex("#2a6fbb"));
    canvas.line(0, 100, 300, 100, 1, Color.BLACK);
    canvas.text("36.9", 15, 36, TextStyle.CAPTION.withSize(8).center());
});
```

There are also `polyline` and `polygon`.

## Fonts

Helvetica, Times and Courier are built in and have the characters of Western European languages.
Add TrueType fonts (`.ttf`) for others, or for your own design:

```java
var backend = new PdfBoxBackend();
backend.fonts()
    .register("Brand", Files.readAllBytes(Path.of("Brand-Regular.ttf")))
    .register("Noto Sans SC", Files.readAllBytes(Path.of("NotoSansSC-Regular.ttf")))
    .fallback("Noto Sans SC");

Pdf.document(backend).addPage(page -> page.text("Hello 你好").fontFamily("Brand")).toBytes();
```

A fallback font writes the characters that the font of a text doesn't have. If no registered font
has a character, the library looks in the fonts installed on the computer, so results can differ
between computers. `useSystemFonts(false)` turns that off. A character that no font has becomes a
question mark and is logged.

Keep one backend for your application: it can write several documents at the same time.

## Spring Boot

`propagatepdf-spring-boot-starter` provides a `RenderingBackend` bean for `Pdf.document(backend)`.
Your own bean of that type replaces it.

| Property | Default | Meaning |
| --- | --- | --- |
| `propagatepdf.strict-validation` | `false` | Fail on a mistake, such as a table row with too many cells, instead of logging it. |
| `propagatepdf.system-fonts` | `true` | Use the computer's fonts for characters that no other font has. |

## Modules

| Module | Content |
| --- | --- |
| `propagatepdf-core` | The builders and the layout |
| `propagatepdf-pdfbox` | Writes PDF files |
| `propagatepdf-test` | Assertions and layout snapshots for your tests |
| `propagatepdf-spring-boot-starter` | Spring Boot setup |
| `propagatepdf-bom` | The versions of all modules |
| `examples` | An invoice, and a report with a chart |

To run an example, call `mvn install` once, then `mvn exec:java -pl examples/report-example`. It
prints where it wrote the file.

## Limits

- Right-to-left scripts such as Arabic and Hebrew, and scripts whose letters combine, such as
  Devanagari, are not laid out correctly.
- Words are not hyphenated.
- PostScript fonts (`.otf` with CFF outlines) and color emoji can't be used.
- There are no links, bookmarks, form fields or PDF/A files.
