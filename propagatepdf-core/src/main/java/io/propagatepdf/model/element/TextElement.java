package io.propagatepdf.model.element;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.style.TextStyle.Alignment;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.engine.layout.LineBreaker;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A text of one or more styles that flow on the same lines. It may break to a new page between
 * lines. The first span's alignment holds for the whole text.
 *
 * @param spans  must not be empty
 */
public record TextElement(List<TextSpan> spans, BoxStyle boxStyle) implements LayoutElement {

    public TextElement {
        if (spans == null || spans.isEmpty())
            throw new IllegalArgumentException("TextElement must have at least one span");
        spans = List.copyOf(spans);
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    public static TextElement of(String text) {
        return new TextElement(List.of(TextSpan.of(text)), BoxStyle.NONE);
    }

    public static TextElement of(String text, TextStyle style) {
        return new TextElement(List.of(new TextSpan(text, style)), BoxStyle.NONE);
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        float total = boxStyle.verticalOverhead();
        for (var line : breakLines(constraint, ctx)) total += line.height(ctx.fontMetrics());
        return total;
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        float innerWidth = boxStyle.innerWidth(constraint.widthPt());
        float left       = ctx.cursorX() + boxStyle.margin().left();
        float x          = left + boxStyle.padding().left();
        var   content    = new ArrayList<ResolvedFragment>();

        ctx.advanceCursor(boxStyle.margin().top());
        float top = ctx.pageY();
        ctx.advanceCursor(boxStyle.padding().top());

        for (var line : breakLines(constraint, ctx)) {
            float height = line.height(ctx.fontMetrics());
            if (!ctx.fits(height) && !ctx.atPageTop()) PageSplitter.newPage(content, ctx);
            content.add(draw(line, x, ctx.pageY(), innerWidth, height));
            ctx.advanceCursor(height);
        }

        ctx.advanceCursor(boxStyle.padding().bottom());
        var result = BoxPainter.paint(boxStyle, left, top,
            constraint.widthPt() - boxStyle.margin().horizontal(), content, ctx);
        ctx.advanceCursor(boxStyle.margin().bottom());
        return result;
    }

    private List<LineBreaker.Line> breakLines(SizeConstraint constraint, LayoutContext ctx) {
        return LineBreaker.breakLines(
            spans, ctx.fontMetrics(), boxStyle.innerWidth(constraint.widthPt()));
    }

    private ResolvedFragment draw(LineBreaker.Line line, float x, float y, float width, float height) {
        var alignment = spans.get(0).style().alignment();
        if (alignment == Alignment.JUSTIFY && line.endsParagraph()) alignment = Alignment.LEFT;

        if (line.spans().size() > 1) {
            return new ResolvedFragment.DrawSpans(x, y, width, height, line.spans(), alignment);
        }
        var span  = line.spans().get(0);
        var style = span.style().alignment() == alignment
            ? span.style() : span.style().withAlignment(alignment);
        return new ResolvedFragment.DrawText(x, y, width, height, span.text(), style);
    }
}
