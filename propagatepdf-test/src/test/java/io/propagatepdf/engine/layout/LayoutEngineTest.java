package io.propagatepdf.engine.layout;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.*;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("LayoutEngine")
class LayoutEngineTest {

    // A4: content area = 595 - 72 = 523 wide, 842 - 72 = 770 tall
    private static final float MARGIN = 36f;

    private LayoutEngine engine;

    @BeforeEach
    void setUp() {
        // Default engine with stub font metrics (accurate enough for structural tests)
        engine = LayoutEngine.defaultEngine();
    }

    private DocumentElement singlePageDoc(LayoutElement... bodyChildren) {
        var body = ColumnElement.of(List.of(bodyChildren));
        var page = new PageElement(null, null, body, null, 0f);
        return new DocumentElement(PageSizes.A4, MARGIN, "Test", "", "", "", List.of(page));
    }

    private static TextElement text(String content) {
        return TextElement.of(content, TextStyle.BODY);
    }

    @Nested
    @DisplayName("basic resolution")
    class BasicResolution {

        @Test
        @DisplayName("a single-page document with one text element resolves to exactly one page")
        void singlePage_oneResult() {
            var doc = singlePageDoc(text("Hello, world!"));
            var pages = engine.resolve(doc);

            assertThat(pages).hasSize(1);
        }

        @Test
        @DisplayName("resolved page has page number 1")
        void singlePage_numberIsOne() {
            var doc = singlePageDoc(text("Hello"));
            var pages = engine.resolve(doc);

            assertThat(pages.get(0).pageNumber()).isEqualTo(1);
        }

        @Test
        @DisplayName("resolved page has the document's page size")
        void singlePage_correctPageSize() {
            var doc = singlePageDoc(text("Hello"));
            var pages = engine.resolve(doc);

            assertThat(pages.get(0).pageSize()).isEqualTo(PageSizes.A4);
        }

        @Test
        @DisplayName("text element produces at least one DrawText fragment")
        void textElement_producesDrawTextFragment() {
            var doc = singlePageDoc(text("Hello, world!"));
            var pages = engine.resolve(doc);

            boolean hasText = pages.stream()
                .flatMap(p -> p.fragments().stream())
                .anyMatch(f -> f instanceof ResolvedFragment.DrawText);

            assertThat(hasText).isTrue();
        }

        @Test
        @DisplayName("no ResolvedPage contains a PageBoundary sentinel fragment")
        void noPageContains_pageBoundarySentinel() {
            var doc = singlePageDoc(text("one"), text("two"), text("three"));
            var pages = engine.resolve(doc);

            assertThat(pages)
                .flatExtracting(ResolvedPage::fragments)
                .noneMatch(f -> f instanceof ResolvedFragment.PageBoundary);
        }
    }

    @Nested
    @DisplayName("explicit page breaks")
    class ExplicitPageBreaks {

        @Test
        @DisplayName("a PageBreakElement splits the document into two pages")
        void explicitBreak_twoPages() {
            var doc = singlePageDoc(
                text("Page one"),
                new PageBreakElement(),
                text("Page two")
            );
            var pages = engine.resolve(doc);

            assertThat(pages).hasSize(2);
        }

        @Test
        @DisplayName("two explicit page breaks produce three pages")
        void twoBreaks_threePages() {
            var doc = singlePageDoc(
                text("Page one"),
                new PageBreakElement(),
                text("Page two"),
                new PageBreakElement(),
                text("Page three")
            );
            var pages = engine.resolve(doc);

            assertThat(pages).hasSize(3);
        }

        @Test
        @DisplayName("page numbers are sequential after breaks")
        void pageNumbers_sequential() {
            var doc = singlePageDoc(
                text("A"), new PageBreakElement(), text("B"), new PageBreakElement(), text("C")
            );
            var pages = engine.resolve(doc);

            assertThat(pages).extracting(ResolvedPage::pageNumber)
                             .containsExactly(1, 2, 3);
        }

    }

    @Nested
    @DisplayName("multi-page document elements")
    class MultiPageDocumentElements {

        @Test
        @DisplayName("a DocumentElement with two PageElements produces at least two pages")
        void twoPageElements_atLeastTwoPages() {
            var body1 = ColumnElement.of(text("Page 1 body"));
            var body2 = ColumnElement.of(text("Page 2 body"));
            var page1 = new PageElement(null, null, body1, null, 0f);
            var page2 = new PageElement(null, null, body2, null, 0f);
            var doc   = new DocumentElement(
                PageSizes.A4, MARGIN, "doc", "", "", "", List.of(page1, page2));

            var pages = engine.resolve(doc);

            assertThat(pages.size()).isGreaterThanOrEqualTo(2);
        }
    }

    @Nested
    @DisplayName("token substitution")
    class TokenSubstitution {

        @Test
        @DisplayName("{totalPages} in a footer is substituted with the correct count")
        void totalPagesToken_substituted() {
            // Footer text contains the token
            var footerText = TextElement.of("Page {pageNumber} of {totalPages}");
            var footer     = HeaderFooterElement.footer(footerText);
            var body       = ColumnElement.of(text("content"), new PageBreakElement(), text("p2"));
            var page       = new PageElement(null, footer, body, null, 0f);
            var doc        = new DocumentElement(
                PageSizes.A4, MARGIN, "doc", "", "", "", List.of(page));

            var pages = engine.resolve(doc);

            // Find any DrawText containing "of 2" — total should be 2
            boolean found = pages.stream()
                .flatMap(p -> p.fragments().stream())
                .filter(f -> f instanceof ResolvedFragment.DrawText)
                .map(f -> ((ResolvedFragment.DrawText) f).text())
                .anyMatch(t -> t.contains("of 2"));

            assertThat(found)
                .as("Expected to find 'of 2' in some DrawText fragment")
                .isTrue();
        }

        @Test
        @DisplayName("engine with totalPagesKnownAfterResolve=false skips substitution")
        void tokenSubstitutionSkipped_whenDisabled() {
            var config = EngineConfig.builder()
                .totalPagesKnownAfterResolve(false)
                .build();
            var noSubEngine = LayoutEngine.withConfig(config, FontMetrics.stub());

            var doc = singlePageDoc(text("Page {pageNumber} of {totalPages}"));
            var pages = noSubEngine.resolve(doc);

            // Tokens should remain un-replaced
            boolean hasUnreplaced = pages.stream()
                .flatMap(p -> p.fragments().stream())
                .filter(f -> f instanceof ResolvedFragment.DrawText)
                .map(f -> ((ResolvedFragment.DrawText) f).text())
                .anyMatch(t -> t.contains("{totalPages}"));

            assertThat(hasUnreplaced).isTrue();
        }
    }

    @Nested
    @DisplayName("validation")
    class ValidationTests {

        @Test
        @DisplayName("strict engine rejects a document with a column-count mismatch in a table")
        void strictMode_rejectsTableColumnMismatch() {
            var strictEngine = LayoutEngine.withConfig(
                EngineConfig.builder().strictValidation(true).build(),
                FontMetrics.stub()
            );

            // Table has 2 columns but header row has 3 cells (effectiveColumnCount = 3)
            var cell = TableCell.of(text("cell"));
            var badHeaderRow = TableRow.header(List.of(cell, cell, cell)); // 3 cells
            var col1 = TableColumn.relative(1f);
            var col2 = TableColumn.relative(1f);                           // only 2 columns
            var bodyRow = TableRow.body(List.of(cell, cell));

            var table = new TableElement(
                List.of(col1, col2),
                List.of(badHeaderRow),
                List.of(bodyRow),
                BoxStyle.NONE
            );
            var doc = singlePageDoc(table);

            assertThatExceptionOfType(LayoutException.class)
                .isThrownBy(() -> strictEngine.resolve(doc))
                .withMessageContaining("column count");
        }

        @Test
        @DisplayName("lenient engine logs but does not throw on table column mismatch")
        void lenientMode_logsButContinues() {
            // Same bad doc — default engine is lenient
            var cell = TableCell.of(text("x"));
            var badRow = TableRow.header(List.of(cell, cell, cell));
            var bodyRow = TableRow.body(List.of(cell, cell));
            var table = new TableElement(
                List.of(TableColumn.relative(1f), TableColumn.relative(1f)),
                List.of(badRow), List.of(bodyRow),
                BoxStyle.NONE
            );
            var doc = singlePageDoc(table);

            // Should not throw
            assertThatCode(() -> engine.resolve(doc))
                .doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("KeepTogetherElement integration")
    class KeepTogetherIntegration {

        @Test
        @DisplayName("content that fits on the page is not preceded by a page break")
        void fits_noExtraBreak() {
            var keeper = KeepTogetherElement.of(SpacerElement.of(40f));
            var doc    = singlePageDoc(keeper);
            var pages  = engine.resolve(doc);

            // Only one page — no spurious break was inserted
            assertThat(pages).hasSize(1);
        }
    }
}
