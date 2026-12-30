package io.propagatepdf.engine.paginator;

import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("FragmentSlicer")
class FragmentSlicerTest {

    private static final ResolvedFragment DRAW_TEXT =
        new ResolvedFragment.DrawText(10, 10, 100, 14, "hello", TextStyle.BODY);

    private static final ResolvedFragment PAGE_BREAK =
        new ResolvedFragment.PageBoundary(0, 0, PageSizes.A4);

    @Test
    @DisplayName("empty fragment list produces exactly one empty page")
    void emptyList_yieldsOnePage() {
        var pages = FragmentSlicer.slice(List.of(), PageSizes.A4);

        assertThat(pages).hasSize(1);
        assertThat(pages.get(0).pageNumber()).isEqualTo(1);
        assertThat(pages.get(0).fragments()).isEmpty();
    }

    @Test
    @DisplayName("fragments without any PageBoundary produce one page")
    void noPageBreak_onePage() {
        var pages = FragmentSlicer.slice(List.of(DRAW_TEXT, DRAW_TEXT), PageSizes.A4);

        assertThat(pages).hasSize(1);
        assertThat(pages.get(0).fragments()).hasSize(2);
    }

    @Test
    @DisplayName("single-page result has page number 1")
    void singlePage_numberIsOne() {
        var pages = FragmentSlicer.slice(List.of(DRAW_TEXT), PageSizes.A4);
        assertThat(pages.get(0).pageNumber()).isEqualTo(1);
    }

    @Test
    @DisplayName("one PageBoundary produces two pages")
    void oneBreak_twoPages() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).fragments()).hasSize(1);
        assertThat(pages.get(1).fragments()).hasSize(1);
    }

    @Test
    @DisplayName("two PageBoundaries produce three pages")
    void twoBreaks_threePages() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK, DRAW_TEXT, PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).hasSize(3);
    }

    @Test
    @DisplayName("page numbers are sequential starting at 1")
    void pageNumbers_areSequential() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK, DRAW_TEXT, PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).extracting(ResolvedPage::pageNumber)
                         .containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("PageBoundary sentinels are stripped from page fragment lists")
    void pageBoundary_isStripped() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        for (var page : pages) {
            assertThat(page.fragments())
                .noneMatch(f -> f instanceof ResolvedFragment.PageBoundary);
        }
    }

    @Test
    @DisplayName("first page uses the default size")
    void firstPage_usesDefaultSize() {
        var pages = FragmentSlicer.slice(List.of(DRAW_TEXT), PageSizes.LETTER);
        assertThat(pages.get(0).pageSize()).isEqualTo(PageSizes.LETTER);
    }

    @Test
    @DisplayName("PageBoundary carrying a custom size sets that size on the next page")
    void customPageSize_isRespected() {
        var landscape = PageSizes.A4.landscape();
        var customBreak = new ResolvedFragment.PageBoundary(0, 0, landscape);
        var fragments = List.of(DRAW_TEXT, customBreak, DRAW_TEXT);

        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages.get(0).pageSize()).isEqualTo(PageSizes.A4);
        assertThat(pages.get(1).pageSize()).isEqualTo(landscape);
    }

    @Test
    @DisplayName("PageBoundary at list start produces an empty first page")
    void leadingBreak_emptyFirstPage() {
        var fragments = List.of(PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).fragments()).isEmpty();
        assertThat(pages.get(1).fragments()).hasSize(1);
    }

    @Test
    @DisplayName("PageBoundary at list end produces an empty final page")
    void trailingBreak_emptyLastPage() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).fragments()).hasSize(1);
        assertThat(pages.get(1).fragments()).isEmpty();
    }

    @Test
    @DisplayName("consecutive PageBoundaries produce a blank page between them")
    void consecutiveBreaks_blankMiddlePage() {
        var fragments = List.of(DRAW_TEXT, PAGE_BREAK, PAGE_BREAK, DRAW_TEXT);
        var pages = FragmentSlicer.slice(fragments, PageSizes.A4);

        assertThat(pages).hasSize(3);
        assertThat(pages.get(1).fragments()).isEmpty();
    }
}
