package io.propagatepdf.api;

import io.propagatepdf.api.builder.DocumentBuilder;

/**
 * Starting point for making a PDF.
 *
 * <pre>{@code
 * Pdf.document()
 *     .pageSize(PageSizes.A4)
 *     .title("Prices")
 *     .addPage(page -> {
 *         page.header(h -> h.text("Company name").bold());
 *         page.footer(f -> f.text("Page {pageNumber} of {totalPages}").alignRight());
 *         page.text("Prices").fontSize(18).bold();
 *         page.table(t -> {
 *             t.columns(c -> c.relative(3).relative(1)).cellPadding(4);
 *             t.header(h -> {
 *                 h.cell().text("Item").bold();
 *                 h.cell().text("Price").bold().alignRight();
 *             });
 *             t.body(b -> {
 *                 b.cell().text("Widget");
 *                 b.cell().text("$9.99").alignRight();
 *             });
 *         });
 *     })
 *     .buildPdf("prices.pdf");
 * }</pre>
 */
public final class Pdf {

    private Pdf() {}

    /** Starts a document that is written by the backend on the classpath. */
    public static DocumentBuilder document() {
        return new DocumentBuilder();
    }

    /** Starts a document that is written by the given backend, for example one with extra fonts. */
    public static DocumentBuilder document(RenderingBackend backend) {
        return new DocumentBuilder(backend);
    }
}
