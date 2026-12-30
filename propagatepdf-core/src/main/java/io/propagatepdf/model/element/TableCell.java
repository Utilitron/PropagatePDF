package io.propagatepdf.model.element;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A cell of a {@link TableRow}. Its background and border fill the height of the row.
 *
 * @param colspan  number of columns the cell covers
 */
public record TableCell(LayoutElement content, int colspan, BoxStyle boxStyle) {

    public TableCell {
        if (content == null)  throw new NullPointerException("TableCell.content");
        if (colspan < 1)      throw new IllegalArgumentException("TableCell.colspan must be >= 1");
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    public static TableCell of(LayoutElement content) {
        return new TableCell(content, 1, BoxStyle.NONE);
    }

    float measure(float width, LayoutContext ctx) {
        return boxStyle.verticalOverhead()
             + content.measure(SizeConstraint.unbounded(boxStyle.innerWidth(width)), ctx);
    }

    List<ResolvedFragment> resolve(float width, float height, LayoutContext ctx) {
        var   result = new ArrayList<ResolvedFragment>();
        var   margin = boxStyle.margin();
        float x      = ctx.cursorX() + margin.left();
        float y      = ctx.pageY() + margin.top();
        BoxPainter.addBox(result, boxStyle, x, y, width - margin.horizontal(),
            y + height - margin.vertical());

        ctx.pushHorizontalOffset(margin.left() + boxStyle.padding().left());
        ctx.advanceCursor(margin.top() + boxStyle.padding().top());
        result.addAll(content.resolve(SizeConstraint.unbounded(boxStyle.innerWidth(width)), ctx));
        ctx.popHorizontalOffset();
        return result;
    }
}
