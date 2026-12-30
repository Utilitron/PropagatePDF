package io.propagatepdf.model.element;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * Places its children below one another. A column may run over several pages.
 *
 * @param children   must not be empty
 * @param spacingPt  gap between children
 */
public record ColumnElement(
    List<LayoutElement> children,
    float               spacingPt,
    BoxStyle            boxStyle
) implements LayoutElement {

    public ColumnElement {
        if (children == null || children.isEmpty())
            throw new IllegalArgumentException("ColumnElement must have at least one child");
        if (spacingPt < 0) throw new IllegalArgumentException("spacingPt must be >= 0");
        children = List.copyOf(children);
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    public static ColumnElement of(List<LayoutElement> children) {
        return new ColumnElement(children, 0f, BoxStyle.NONE);
    }

    public static ColumnElement of(LayoutElement... children) {
        return of(List.of(children));
    }

    public ColumnElement withSpacing(float pt)        { return new ColumnElement(children, pt, boxStyle); }
    public ColumnElement withBoxStyle(BoxStyle style) { return new ColumnElement(children, spacingPt, style); }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        var   inner = SizeConstraint.unbounded(boxStyle.innerWidth(constraint.widthPt()));
        float total = boxStyle.verticalOverhead() + spacingPt * (children.size() - 1);
        for (var child : children) total += child.measure(inner, ctx);
        return total;
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        float innerWidth = boxStyle.innerWidth(constraint.widthPt());
        var   content    = new ArrayList<ResolvedFragment>();

        ctx.advanceCursor(boxStyle.margin().top());
        float top = ctx.pageY();
        ctx.advanceCursor(boxStyle.padding().top());
        ctx.pushHorizontalOffset(boxStyle.margin().left() + boxStyle.padding().left());

        for (int i = 0; i < children.size(); i++) {
            if (i > 0 && !ctx.atPageTop()) ctx.advanceCursor(Math.min(spacingPt, ctx.remainingHeight()));
            content.addAll(children.get(i).resolve(ctx.remainingPageSpace().withWidth(innerWidth), ctx));
        }

        ctx.popHorizontalOffset();
        ctx.advanceCursor(boxStyle.padding().bottom());
        var result = BoxPainter.paint(boxStyle, ctx.cursorX() + boxStyle.margin().left(), top,
            constraint.widthPt() - boxStyle.margin().horizontal(), content, ctx);
        ctx.advanceCursor(boxStyle.margin().bottom());
        return result;
    }
}
