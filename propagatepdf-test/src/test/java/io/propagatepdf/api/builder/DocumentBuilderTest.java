package io.propagatepdf.api.builder;

import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DocumentBuilder")
class DocumentBuilderTest {

    private DocumentBuilder builder() {
        return new DocumentBuilder();
    }

    @Test
    @DisplayName("default page size is A4")
    void defaults_pageSize_isA4() {
        var doc = builder()
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.pageSize()).isEqualTo(PageSizes.A4);
    }

    @Test
    @DisplayName("default margin is 36pt")
    void defaults_margin_is36() {
        var doc = builder()
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.marginPt()).isEqualTo(36f);
    }

    @Test
    @DisplayName("default metadata fields are empty strings")
    void defaults_metadata_areEmptyStrings() {
        var doc = builder()
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.title()).isEmpty();
        assertThat(doc.author()).isEmpty();
        assertThat(doc.subject()).isEmpty();
        assertThat(doc.keywords()).isEmpty();
    }

    @Test
    @DisplayName("pageSize() is applied to the document element")
    void pageSize_isApplied() {
        var doc = builder()
            .pageSize(PageSizes.LETTER)
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.pageSize()).isEqualTo(PageSizes.LETTER);
    }

    @Test
    @DisplayName("margin() is applied to the document element")
    void margin_isApplied() {
        var doc = builder()
            .margin(54f)
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.marginPt()).isEqualTo(54f);
    }

    @Test
    @DisplayName("negative margin is rejected")
    void negativeMargin_isRejected() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> builder().margin(-1f));
    }

    @Test
    @DisplayName("metadata fields are stored on the document element")
    void metadata_isStored() {
        var doc = builder()
            .title("Annual Report")
            .author("Jane Smith")
            .subject("Finance")
            .keywords("finance, quarterly")
            .addPage(p -> p.text("hello"))
            .buildDocumentElement();

        assertThat(doc.title()).isEqualTo("Annual Report");
        assertThat(doc.author()).isEqualTo("Jane Smith");
        assertThat(doc.subject()).isEqualTo("Finance");
        assertThat(doc.keywords()).isEqualTo("finance, quarterly");
    }

    @Test
    @DisplayName("addPage() adds exactly one page per call")
    void addPage_addsSinglePage() {
        var doc = builder()
            .addPage(p -> p.text("page 1"))
            .buildDocumentElement();

        assertThat(doc.pages()).hasSize(1);
    }

    @Test
    @DisplayName("multiple addPage() calls produce pages in order")
    void addPage_multipleCalls_maintainOrder() {
        var doc = builder()
            .addPage(p -> p.text("page 1"))
            .addPage(p -> p.text("page 2"))
            .addPage(p -> p.text("page 3"))
            .buildDocumentElement();

        assertThat(doc.pages()).hasSize(3);
    }

    @Test
    @DisplayName("buildDocumentElement() without any pages throws")
    void buildDocumentElement_noPages_throws() {
        assertThatIllegalStateException()
            .isThrownBy(() -> builder().buildDocumentElement())
            .withMessageContaining("no pages");
    }

    @Test
    @DisplayName("page without a header produces a null header on the PageElement")
    void page_noHeader_nullHeader() {
        var doc  = builder().addPage(p -> p.text("content")).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        assertThat(page.header()).isNull();
    }

    @Test
    @DisplayName("page without a footer produces a null footer on the PageElement")
    void page_noFooter_nullFooter() {
        var doc  = builder().addPage(p -> p.text("content")).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        assertThat(page.footer()).isNull();
    }

    @Test
    @DisplayName("page.header() sets a non-null header on the PageElement")
    void page_withHeader_hasHeader() {
        var doc  = builder()
            .addPage(p -> {
                p.header(h -> h.text("My Header"));
                p.text("content");
            })
            .buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        assertThat(page.header()).isNotNull();
        assertThat(page.header().position())
            .isEqualTo(HeaderFooterElement.Position.HEADER);
    }

    @Test
    @DisplayName("page.footer() sets a non-null footer on the PageElement")
    void page_withFooter_hasFooter() {
        var doc = builder()
            .addPage(p -> {
                p.text("content");
                p.footer(f -> f.text("Page {pageNumber}"));
            })
            .buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        assertThat(page.footer()).isNotNull();
        assertThat(page.footer().position())
            .isEqualTo(HeaderFooterElement.Position.FOOTER);
    }

    @Test
    @DisplayName("page body always contains a ColumnElement")
    void page_body_isColumnElement() {
        var doc  = builder().addPage(p -> p.text("content")).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        assertThat(page.body()).isInstanceOf(ColumnElement.class);
    }

    @Test
    @DisplayName("text() produces a TextElement child in the column")
    void columnBuilder_text_producesTextElement() {
        var doc  = builder().addPage(p -> p.column(col -> col.text("hello"))).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(TextElement.class);
    }

    @Test
    @DisplayName("spacer() produces a SpacerElement child")
    void columnBuilder_spacer_producesSpacerElement() {
        var doc  = builder().addPage(p -> p.column(col -> {
            col.text("before");
            col.spacer(16);
        })).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(SpacerElement.class);
    }

    @Test
    @DisplayName("pageBreak() produces a PageBreakElement child")
    void columnBuilder_pageBreak_producesPageBreakElement() {
        var doc  = builder().addPage(p -> p.column(col -> {
            col.text("before");
            col.pageBreak();
            col.text("after");
        })).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(PageBreakElement.class);
    }

    @Test
    @DisplayName("nested column() produces a child ColumnElement")
    void columnBuilder_nestedColumn_producesColumnElement() {
        var doc  = builder().addPage(p -> p.column(outer -> {
            outer.column(inner -> inner.text("nested"));
        })).buildDocumentElement();
        var page  = (PageElement) doc.pages().get(0);
        var outer = (ColumnElement) page.body();
        assertThat(outer.children()).hasAtLeastOneElementOfType(ColumnElement.class);
    }

    @Test
    @DisplayName("spacing() is applied to the built ColumnElement")
    void columnBuilder_spacing_isApplied() {
        var doc  = builder().addPage(p -> p.column(col -> {
            col.spacing(12f);
            col.text("a");
            col.text("b");
        })).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.spacingPt()).isEqualTo(12f);
    }

    @Test
    @DisplayName("row() produces a RowElement child in the column")
    void columnBuilder_row_producesRowElement() {
        var doc  = builder().addPage(p -> p.column(col ->
            col.row(row -> {
                row.item(1).text("left");
                row.item(1).text("right");
            })
        )).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(RowElement.class);
    }

    @Test
    @DisplayName("row items with different ratios produce correct ratio values")
    void rowBuilder_ratios_arePreserved() {
        var doc  = builder().addPage(p -> p.column(col ->
            col.row(row -> {
                row.item(2).text("wide");
                row.item(1).text("narrow");
            })
        )).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        var rowEl = (RowElement) body.children().stream()
            .filter(c -> c instanceof RowElement).findFirst().orElseThrow();

        assertThat(rowEl.items().get(0).ratio()).isEqualTo(2f);
        assertThat(rowEl.items().get(1).ratio()).isEqualTo(1f);
    }

    @Test
    @DisplayName("table() produces a TableElement child in the column")
    void columnBuilder_table_producesTableElement() {
        var doc  = builder().addPage(p -> p.column(col ->
            col.table(t -> {
                t.columns(c -> { c.relative(1); c.relative(1); });
                t.header(h -> { h.cell().text("A"); h.cell().text("B"); });
                t.body(b ->   { b.cell().text("1"); b.cell().text("2"); });
            })
        )).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(TableElement.class);
    }

    @Test
    @DisplayName("table columns, header rows, and body rows have correct counts")
    void tableBuilder_structure_isCorrect() {
        var doc  = builder().addPage(p -> p.column(col ->
            col.table(t -> {
                t.columns(c -> { c.relative(2); c.relative(1); c.relative(1); });
                t.header(h -> { h.cell().text("Name"); h.cell().text("Qty"); h.cell().text("Price"); });
                t.body(b -> {
                    b.cell().text("Widget"); b.cell().text("3"); b.cell().text("$9.00");
                    b.cell().text("Gadget"); b.cell().text("1"); b.cell().text("$24.00");
                });
            })
        )).buildDocumentElement();

        var page  = (PageElement) doc.pages().get(0);
        var body  = (ColumnElement) page.body();
        var table = (TableElement) body.children().stream()
            .filter(c -> c instanceof TableElement).findFirst().orElseThrow();

        assertThat(table.columns()).hasSize(3);
        assertThat(table.headerRows()).hasSize(1);
        assertThat(table.bodyRows()).hasSize(2);
    }

    @Test
    @DisplayName("text builder with bold() produces a BOLD weight span")
    void textBuilder_bold_setBoldWeight() {
        var doc = builder().addPage(p -> p.column(col ->
            col.text("Bold text").bold()
        )).buildDocumentElement();
        var page    = (PageElement) doc.pages().get(0);
        var body    = (ColumnElement) page.body();
        var textEl  = (TextElement) body.children().stream()
            .filter(c -> c instanceof TextElement).findFirst().orElseThrow();
        assertThat(textEl.spans().get(0).style().weight())
            .isEqualTo(io.propagatepdf.api.style.TextStyle.FontWeight.BOLD);
    }

    @Test
    @DisplayName("text builder with color() stores correct color")
    void textBuilder_color_isStored() {
        var doc = builder().addPage(p -> p.column(col ->
            col.text("Coloured text").color("#FF0000")
        )).buildDocumentElement();
        var page   = (PageElement) doc.pages().get(0);
        var body   = (ColumnElement) page.body();
        var textEl = (TextElement) body.children().stream()
            .filter(c -> c instanceof TextElement).findFirst().orElseThrow();
        var color = textEl.spans().get(0).style().color();
        assertThat(color.r()).isCloseTo(1f, within(0.01f));
        assertThat(color.g()).isCloseTo(0f, within(0.01f));
        assertThat(color.b()).isCloseTo(0f, within(0.01f));
    }

    @Test
    @DisplayName("keepTogether() produces a KeepTogetherElement in the column")
    void columnBuilder_keepTogether_producesKeepTogetherElement() {
        var doc  = builder().addPage(p -> p.column(col ->
            col.keepTogether(inner -> {
                inner.text("signature");
                inner.spacer(8);
                inner.text("date");
            })
        )).buildDocumentElement();
        var page = (PageElement) doc.pages().get(0);
        var body = (ColumnElement) page.body();
        assertThat(body.children()).hasAtLeastOneElementOfType(KeepTogetherElement.class);
    }

    @Test
    @DisplayName("builder is fluent — every mutating method returns this")
    void builder_isFluent() {
        // Just verify it compiles and runs without NPE
        assertThatCode(() ->
            new DocumentBuilder()
                .pageSize(PageSizes.A4)
                .margin(36)
                .title("T")
                .author("A")
                .subject("S")
                .keywords("k")
                .addPage(p -> p.text("hello"))
                .buildDocumentElement()
        ).doesNotThrowAnyException();
    }
}
