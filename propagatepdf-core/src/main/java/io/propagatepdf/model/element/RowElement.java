package io.propagatepdf.model.element;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * Places its items side by side. The items share the width by their ratios, and the tallest one
 * sets the height. A row stays on one page unless it is taller than a page.
 *
 * @param items     must not be empty
 * @param gutterPt  gap between items
 */
public record RowElement(
    List<RowItem> items,
    float         gutterPt,
    BoxStyle      boxStyle
) implements LayoutElement {

    public RowElement {
        if (items == null || items.isEmpty())
            throw new IllegalArgumentException("RowElement must have at least one item");
        items = List.copyOf(items);
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        float widthPerRatio = widthPerRatio(constraint);
        float height        = 0f;
        for (var item : items) {
            height = Math.max(height, item.element().measure(
                SizeConstraint.unbounded(item.ratio() * widthPerRatio), ctx));
        }
        return height + boxStyle.verticalOverhead();
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        var   result = new ArrayList<ResolvedFragment>();
        float height = measure(constraint, ctx);

        if (ctx.fits(height)) {
            result.addAll(place(constraint, height, ctx));
        } else if (height <= ctx.bodyHeight()) {
            PageSplitter.newPage(result, ctx);
            result.addAll(place(constraint, height, ctx));
        } else {
            float start     = ctx.cursorY();
            var   fragments = place(constraint, height, ctx);
            ctx.setCursorY(start);
            PageSplitter.place(fragments, height, ctx, result, page -> {});
        }
        return result;
    }

    private List<ResolvedFragment> place(SizeConstraint constraint, float height, LayoutContext ctx) {
        float widthPerRatio = widthPerRatio(constraint);
        float start         = ctx.cursorY();
        float contentTop    = start + boxStyle.margin().top() + boxStyle.padding().top();
        float x             = boxStyle.margin().left() + boxStyle.padding().left();
        var   content       = new ArrayList<ResolvedFragment>();

        for (var item : items) {
            float width = item.ratio() * widthPerRatio;
            ctx.setCursorY(contentTop);
            ctx.pushHorizontalOffset(x);
            content.addAll(ctx.withoutPageBreaks(
                () -> item.element().resolve(SizeConstraint.unbounded(width), ctx)));
            ctx.popHorizontalOffset();
            x += width + gutterPt;
        }

        ctx.setCursorY(start + height - boxStyle.margin().bottom());
        var result = BoxPainter.paint(boxStyle, ctx.cursorX() + boxStyle.margin().left(),
            ctx.marginPt() + start + boxStyle.margin().top(),
            constraint.widthPt() - boxStyle.margin().horizontal(), content, ctx);
        ctx.setCursorY(start + height);
        return result;
    }

    private float widthPerRatio(SizeConstraint constraint) {
        float ratios = 0f;
        for (var item : items) ratios += item.ratio();
        float width = boxStyle.innerWidth(constraint.widthPt()) - gutterPt * (items.size() - 1);
        return Math.max(width, 0f) / ratios;
    }
}
