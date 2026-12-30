package io.propagatepdf.engine.paginator;

import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PageTokenSubstitutor")
class PageTokenSubstitutorTest {

    private static ResolvedFragment.DrawText text(String content) {
        return new ResolvedFragment.DrawText(0, 0, 100, 14, content, TextStyle.BODY);
    }

    private static ResolvedPage page(int pageNumber, ResolvedFragment... fragments) {
        return new ResolvedPage(PageSizes.A4, pageNumber, List.of(fragments));
    }

    @Test
    @DisplayName("{pageNumber} is replaced with the page's 1-based number")
    void pageNumber_isSubstituted() {
        var pages = List.of(
            page(1, text("Page {pageNumber}")),
            page(2, text("Page {pageNumber}"))
        );

        var result = PageTokenSubstitutor.substitute(pages, 2);

        assertText(result, 0, 0, "Page 1");
        assertText(result, 1, 0, "Page 2");
    }

    @Test
    @DisplayName("{totalPages} is replaced with the document total on every page")
    void totalPages_isSubstituted() {
        var pages = List.of(
            page(1, text("of {totalPages}")),
            page(2, text("of {totalPages}"))
        );

        var result = PageTokenSubstitutor.substitute(pages, 5);

        assertText(result, 0, 0, "of 5");
        assertText(result, 1, 0, "of 5");
    }

    @Test
    @DisplayName("{pageNumber} and {totalPages} in the same string are both replaced")
    void combined_bothTokensReplaced() {
        var pages = List.of(page(3, text("Page {pageNumber} of {totalPages}")));

        var result = PageTokenSubstitutor.substitute(pages, 7);

        assertText(result, 0, 0, "Page 3 of 7");
    }

    @Test
    @DisplayName("fragment without tokens is returned as the same object reference")
    void noTokens_sameObjectReturned() {
        var original = page(1, text("plain text with no tokens"));
        var result = PageTokenSubstitutor.substitute(List.of(original), 10);

        // Same object — no unnecessary allocation
        assertThat(result.get(0)).isSameAs(original);
    }

    @Test
    @DisplayName("non-DrawText fragments pass through unchanged")
    void nonTextFragments_passThrough() {
        var rect = new ResolvedFragment.DrawRect(0, 0, 100, 50,
            io.propagatepdf.api.style.Color.WHITE, null, 0f, 0f);
        var pages = List.of(page(1, rect));

        var result = PageTokenSubstitutor.substitute(pages, 3);

        assertThat(result.get(0).fragments().get(0)).isSameAs(rect);
    }

    @Test
    @DisplayName("substituted DrawText preserves all style properties")
    void substitution_preservesStyle() {
        var style = TextStyle.HEADING_1;
        var frag = new ResolvedFragment.DrawText(5f, 10f, 200f, 30f,
            "Page {pageNumber}", style);
        var pages = List.of(page(2, frag));

        var result = PageTokenSubstitutor.substitute(pages, 4);

        var substituted = (ResolvedFragment.DrawText) result.get(0).fragments().get(0);
        assertThat(substituted.style()).isSameAs(style);
        assertThat(substituted.x()).isEqualTo(5f);
        assertThat(substituted.y()).isEqualTo(10f);
        assertThat(substituted.width()).isEqualTo(200f);
        assertThat(substituted.height()).isEqualTo(30f);
        assertThat(substituted.text()).isEqualTo("Page 2");
    }

    @Test
    @DisplayName("empty page list returns empty list")
    void emptyInput_emptyOutput() {
        var result = PageTokenSubstitutor.substitute(List.of(), 0);
        assertThat(result).isEmpty();
    }

    private void assertText(List<ResolvedPage> pages, int pageIdx, int fragIdx, String expected) {
        var frag = (ResolvedFragment.DrawText) pages.get(pageIdx).fragments().get(fragIdx);
        assertThat(frag.text()).isEqualTo(expected);
    }
}
