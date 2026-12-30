package io.propagatepdf.testing;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.model.element.DocumentElement;

/** Sample documents for tests. */
public final class DocumentFixtures {

    private DocumentFixtures() {}

    /** One page with the text "Hello, world!". */
    public static DocumentElement singlePageHello() {
        return Pdf.document()
            .addPage(page -> page
                .column(col -> col
                    .text("Hello, world!")))
            .buildDocumentElement();
    }

    /** Lines of text below each other. More than 60 of them need a second page. */
    public static DocumentElement multiPageOverflow(int lineCount) {
        if (lineCount <= 0) throw new IllegalArgumentException("lineCount must be > 0");
        return Pdf.document()
            .addPage(page -> page
                .column(col -> {
                    for (int i = 1; i <= lineCount; i++) {
                        col.text("Line " + i + " of " + lineCount);
                    }
                }))
            .buildDocumentElement();
    }

    /** Two pages with the page number in the header and a text in the footer. */
    public static DocumentElement withHeaderAndFooter() {
        return Pdf.document()
            .addPage(page -> page
                .header(h -> h.text("PropagatePDF Report  |  Page {pageNumber} of {totalPages}"))
                .footer(f -> f.text("CONFIDENTIAL"))
                .column(col -> {
                    for (int i = 1; i <= 60; i++) col.text("Paragraph " + i);
                }))
            .buildDocumentElement();
    }

    /** A table with a header and more rows than fit on one page. */
    public static DocumentElement tableWithHeaderRepeat() {
        return Pdf.document()
            .addPage(page -> page
                .column(col -> col
                    .table(t -> {
                        t.columns(c -> {
                            c.relative(1);
                            c.relative(2);
                            c.relative(1);
                        });
                        t.header(h -> {
                            h.cell().text("ID");
                            h.cell().text("Description");
                            h.cell().text("Amount");
                        });
                        t.body(b -> {
                            for (int i = 1; i <= 80; i++) {
                                final int row = i;
                                b.cell().text(String.valueOf(row));
                                b.cell().text("Item " + row);
                                b.cell().text("$" + (row * 9.99));
                            }
                        });
                    })))
            .buildDocumentElement();
    }

    /** Lines for a signature that must stay together near the end of the first page. */
    public static DocumentElement keepTogetherSignatureBlock() {
        return Pdf.document()
            .addPage(page -> page
                .column(col -> {
                    for (int i = 0; i < 48; i++) col.text("Filler paragraph " + (i + 1));
                    col.keepTogether(kt -> {
                        kt.text("Signed by: ______________________");
                        kt.text("Date: ___________________________");
                        kt.text("Title: __________________________");
                    });
                }))
            .buildDocumentElement();
    }
}
