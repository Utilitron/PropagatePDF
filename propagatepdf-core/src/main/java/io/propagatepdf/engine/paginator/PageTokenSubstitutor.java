package io.propagatepdf.engine.paginator;

import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;

import java.util.List;

/**
 * Replaces {@code {pageNumber}} and {@code {totalPages}} in texts, once the number of pages is
 * known.
 */
public final class PageTokenSubstitutor {

    public static final String TOKEN_PAGE_NUMBER = "{pageNumber}";
    public static final String TOKEN_TOTAL_PAGES = "{totalPages}";

    private PageTokenSubstitutor() {}

    /** Returns the pages with the numbers filled in. Pages without tokens are returned as they are. */
    public static List<ResolvedPage> substitute(List<ResolvedPage> pages, int totalPages) {
        return pages.stream().map(page -> substitute(page, totalPages)).toList();
    }

    private static ResolvedPage substitute(ResolvedPage page, int totalPages) {
        if (page.fragments().stream().noneMatch(PageTokenSubstitutor::hasToken)) return page;
        return new ResolvedPage(page.pageSize(), page.pageNumber(), page.fragments().stream()
            .map(fragment -> substitute(fragment, page.pageNumber(), totalPages))
            .toList());
    }

    private static boolean hasToken(ResolvedFragment fragment) {
        return switch (fragment) {
            case ResolvedFragment.DrawText text   -> hasToken(text.text());
            case ResolvedFragment.DrawSpans spans ->
                spans.spans().stream().anyMatch(span -> hasToken(span.text()));
            default -> false;
        };
    }

    private static boolean hasToken(String text) {
        return text.contains(TOKEN_PAGE_NUMBER) || text.contains(TOKEN_TOTAL_PAGES);
    }

    private static ResolvedFragment substitute(ResolvedFragment fragment, int pageNumber, int totalPages) {
        return switch (fragment) {
            case ResolvedFragment.DrawText t -> new ResolvedFragment.DrawText(
                t.x(), t.y(), t.width(), t.height(),
                substitute(t.text(), pageNumber, totalPages), t.style());
            case ResolvedFragment.DrawSpans s -> new ResolvedFragment.DrawSpans(
                s.x(), s.y(), s.width(), s.height(),
                s.spans().stream()
                    .map(span -> new TextSpan(substitute(span.text(), pageNumber, totalPages), span.style()))
                    .toList(),
                s.alignment());
            default -> fragment;
        };
    }

    private static String substitute(String text, int pageNumber, int totalPages) {
        return text
            .replace(TOKEN_PAGE_NUMBER, String.valueOf(pageNumber))
            .replace(TOKEN_TOTAL_PAGES, String.valueOf(totalPages));
    }
}
