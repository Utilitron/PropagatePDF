package io.propagatepdf.model.element;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A section that starts on a new page and fills as many pages as its body needs. Each of them
 * gets the header and the footer.
 *
 * @param header            may be {@code null}
 * @param footer            may be {@code null}
 * @param overridePageSize  page size of this section; {@code null} for the document's
 * @param overrideMarginPt  margin of this section; 0 for the document's
 */
public record PageElement(
    HeaderFooterElement header,
    HeaderFooterElement footer,
    ColumnElement       body,
    PageSize            overridePageSize,
    float               overrideMarginPt
) implements LayoutElement {

    public PageElement {
        if (body == null) throw new NullPointerException("PageElement.body must not be null");
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return heightOf(header, constraint, ctx) + body.measure(constraint, ctx)
             + heightOf(footer, constraint, ctx);
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        float footerHeight = heightOf(footer, constraint, ctx);

        ctx.setBodyBand(heightOf(header, constraint, ctx), footerHeight);
        var   bodyFragments = body.resolve(constraint, ctx);
        float bodyEnd       = ctx.cursorY();
        ctx.setBodyBand(0f, 0f);

        var headerFragments = stamp(header, 0f, constraint, ctx);
        var footerFragments = stamp(footer, ctx.contentHeight() - footerHeight, constraint, ctx);

        var result = new ArrayList<ResolvedFragment>(headerFragments);
        for (var fragment : bodyFragments) {
            if (fragment instanceof ResolvedFragment.PageBoundary) {
                result.addAll(footerFragments);
                result.add(fragment);
                result.addAll(headerFragments);
            } else {
                result.add(fragment);
            }
        }
        result.addAll(footerFragments);

        ctx.setCursorY(bodyEnd);
        return result;
    }

    private static float heightOf(HeaderFooterElement element, SizeConstraint constraint, LayoutContext ctx) {
        return element == null ? 0f : element.measure(constraint, ctx);
    }

    private static List<ResolvedFragment> stamp(HeaderFooterElement element, float top,
                                                SizeConstraint constraint, LayoutContext ctx) {
        if (element == null) return List.of();
        ctx.setCursorY(top);
        return ctx.withoutPageBreaks(() -> element.resolve(constraint, ctx));
    }
}
