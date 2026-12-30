package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * An area with a drawing, such as a chart. It stays on one page, and is made smaller when it is
 * larger than the room there.
 *
 * @param drawing  what to draw, in coordinates from the area's top left corner; the y of a text
 *                 is its baseline
 */
public record CanvasElement(
    float                  widthPt,
    float                  heightPt,
    List<ResolvedFragment> drawing
) implements LayoutElement {

    public CanvasElement {
        if (widthPt <= 0 || heightPt <= 0)
            throw new IllegalArgumentException("The size of a canvas must be > 0");
        drawing = List.copyOf(drawing);
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return heightPt * scale(constraint, ctx);
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        float scale  = scale(constraint, ctx);
        float height = heightPt * scale;
        var   result = new ArrayList<ResolvedFragment>();
        if (!ctx.fits(height) && !ctx.atPageTop()) PageSplitter.newPage(result, ctx);

        result.add(new ResolvedFragment.DrawCanvas(ctx.cursorX(), ctx.pageY(), widthPt * scale, height,
            scale, drawing.stream().map(fragment -> fromBaseline(fragment, ctx)).toList()));
        ctx.advanceCursor(height);
        return result;
    }

    private float scale(SizeConstraint constraint, LayoutContext ctx) {
        return Math.min(1f, Math.min(constraint.widthPt() / widthPt, ctx.bodyHeight() / heightPt));
    }

    private static ResolvedFragment fromBaseline(ResolvedFragment fragment, LayoutContext ctx) {
        if (!(fragment instanceof ResolvedFragment.DrawText t)) return fragment;
        return new ResolvedFragment.DrawText(t.x(), t.y() - ctx.fontMetrics().ascent(t.style()),
            t.width(), t.height(), t.text(), t.style());
    }
}
