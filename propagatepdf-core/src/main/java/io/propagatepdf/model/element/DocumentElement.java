package io.propagatepdf.model.element;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A whole document.
 *
 * @param pageSize  size of pages that don't set their own
 * @param marginPt  margin of pages that don't set their own
 * @param pages     the page sections; must not be empty
 */
public record DocumentElement(
    PageSize          pageSize,
    float             marginPt,
    String            title,
    String            author,
    String            subject,
    String            keywords,
    List<PageElement> pages
) implements LayoutElement {

    public DocumentElement {
        if (pages == null || pages.isEmpty())
            throw new IllegalArgumentException("DocumentElement must have at least one page");
        pages = List.copyOf(pages);
    }

    /** The size a page of this document has. */
    public PageSize pageSizeOf(PageElement page) {
        return page.overridePageSize() != null ? page.overridePageSize() : pageSize;
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        float total = 0f;
        for (var page : pages) total += page.measure(constraint, ctx);
        return total;
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        var result = new ArrayList<ResolvedFragment>();
        for (int i = 0; i < pages.size(); i++) {
            var page = pages.get(i);
            ctx.usePage(pageSizeOf(page), page.overrideMarginPt() > 0 ? page.overrideMarginPt() : marginPt);
            if (i > 0) PageSplitter.newPage(result, ctx);
            result.addAll(page.resolve(ctx.remainingPageSpace(), ctx));
        }
        return result;
    }
}
