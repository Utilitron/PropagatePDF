package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.builder.TableBuilder;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.engine.layout.LayoutEngine;
import io.propagatepdf.model.geometry.ResolvedFragment.DrawText;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Table report")
class TableReportTest {

    private static io.propagatepdf.api.builder.DocumentBuilder report(Consumer<TableBuilder> body) {
        return Pdf.document().pageSize(PageSizes.A4).margin(36f).title("People")
            .addPage(page -> {
                page.header(h -> h.text("People report").bold());
                page.footer(f -> f.text("Page {pageNumber} of {totalPages}").alignRight());
                page.table(t -> {
                    t.columns(c -> c.relative(1f).relative(3f)).cellPadding(4f);
                    t.header(h -> { h.cell().text("Number").bold(); h.cell().text("Name").bold(); });
                    body.accept(t);
                });
            });
    }

    private static void row(TableBuilder table, String number, String name) {
        table.body(b -> {
            var cell = b.cell();
            cell.borderBottom(0.5f, Color.fromHex("#cccccc"));
            cell.text(number).alignRight();
            b.cell().text(name);
        });
    }

    private static List<String> pageTexts(io.propagatepdf.api.builder.DocumentBuilder report) throws Exception {
        var out = new ByteArrayOutputStream();
        report.buildPdf(out);
        var texts = new ArrayList<String>();
        try (var pdf = Loader.loadPDF(out.toByteArray())) {
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                var stripper = new PDFTextStripper();
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                texts.add(stripper.getText(pdf));
            }
        }
        return texts;
    }

    @Test
    @DisplayName("every page has the header, the column names, its number and only whole rows")
    void severalPages() throws Exception {
        var texts = pageTexts(report(t -> {
            for (int i = 1; i <= 150; i++) row(t, String.valueOf(i), "Person" + i + ".");
        }));

        assertThat(texts.size()).isGreaterThan(2);
        for (int i = 0; i < texts.size(); i++) {
            assertThat(texts.get(i))
                .contains("People report", "Number", "Page " + (i + 1) + " of " + texts.size());
        }
        String all = String.join("", texts);
        for (int i = 1; i <= 150; i++) {
            assertThat(all).containsOnlyOnce("Person" + i + ".");
        }
    }

    @Test
    @DisplayName("nothing is placed outside the margins or on top of the footer")
    void staysInsideThePage() {
        List<ResolvedPage> pages = LayoutEngine.defaultEngine().resolve(report(t -> {
            for (int i = 1; i <= 150; i++) row(t, String.valueOf(i), "Person" + i);
        }).buildDocumentElement());

        for (var page : pages) {
            var texts = page.fragments().stream()
                .filter(DrawText.class::isInstance).map(DrawText.class::cast).toList();
            var footer = texts.get(texts.size() - 1);
            assertThat(footer.text()).startsWith("Page ");
            assertThat(footer.y() + footer.height()).isLessThanOrEqualTo(page.pageSize().heightPt() - 35.9f);
            assertThat(texts.subList(0, texts.size() - 1)).allSatisfy(text -> {
                assertThat(text.y()).isGreaterThanOrEqualTo(36f);
                assertThat(text.y() + text.height()).isLessThanOrEqualTo(footer.y() + 0.1f);
            });
        }
    }

    @Test
    @DisplayName("cells sit in their own columns")
    void columns() throws Exception {
        var out = new ByteArrayOutputStream();
        report(t -> row(t, "17", "Ann")).buildPdf(out);
        try (var pdf = Loader.loadPDF(out.toByteArray())) {
            float firstColumn = (595.28f - 72f) / 4;
            var stripper = new PDFTextStripperByArea();
            stripper.addRegion("first", new Rectangle2D.Float(36f, 36f, firstColumn, 200f));
            stripper.addRegion("second", new Rectangle2D.Float(36f + firstColumn, 36f, 300f, 200f));
            stripper.extractRegions(pdf.getPage(0));
            assertThat(stripper.getTextForRegion("first")).contains("17").doesNotContain("Ann");
            assertThat(stripper.getTextForRegion("second")).contains("Ann").doesNotContain("17");
        }
    }

    @Test
    @DisplayName("a row taller than a page continues on the next one without losing a line")
    void tallRow() throws Exception {
        var text = new StringBuilder();
        for (int i = 1; i <= 200; i++) text.append("line").append(i).append(".\n");
        var texts = pageTexts(report(t -> {
            row(t, "1", text.toString().strip());
            row(t, "2", "after");
        }));

        assertThat(texts.size()).isGreaterThan(2);
        String all = String.join("", texts);
        for (int i = 1; i <= 200; i++) assertThat(all).containsOnlyOnce("line" + i + ".");
        assertThat(texts.get(texts.size() - 1)).contains("after");
    }

    @Test
    @DisplayName("a word wider than its column is cut")
    void longWord() throws Exception {
        var texts = pageTexts(report(t -> row(t, "1234567890123456789012345678901234567890", "x")));
        assertThat(texts).hasSize(1);
        assertThat(texts.get(0)).doesNotContain("1234567890123456789012345678901234567890");
    }
}
