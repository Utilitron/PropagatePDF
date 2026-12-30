package io.propagatepdf.model.element;

import io.propagatepdf.api.style.Border;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;

import java.util.ArrayList;
import java.util.List;

/** Draws the background and border of a box behind its content, on every page the box covers. */
final class BoxPainter {

    private BoxPainter() {}

    /**
     * Adds the box to content that has just been placed.
     *
     * @param x        left edge of the box on the page
     * @param top      top edge of the box, on the page where the content starts
     * @param content  what the box contains; the box ends at the context's current position
     */
    static List<ResolvedFragment> paint(BoxStyle style, float x, float top, float width,
                                        List<ResolvedFragment> content, LayoutContext ctx) {
        if (!style.isVisible()) return content;

        var     result  = new ArrayList<ResolvedFragment>();
        var     onPage  = new ArrayList<ResolvedFragment>();
        float   pageTop = top;
        boolean started = false;
        for (var fragment : content) {
            if (fragment instanceof ResolvedFragment.PageBoundary) {
                if (!onPage.isEmpty()) {
                    addBox(result, style, x, pageTop, width, ctx.bodyBottomY(), !started, false);
                    started = true;
                }
                result.addAll(onPage);
                result.add(fragment);
                onPage.clear();
                pageTop = ctx.bodyTopY();
            } else {
                onPage.add(fragment);
            }
        }
        addBox(result, style, x, pageTop, width, ctx.pageY(), !started, true);
        result.addAll(onPage);
        return result;
    }

    /** Adds a box that lies on one page as a whole. */
    static void addBox(List<ResolvedFragment> result, BoxStyle style,
                       float x, float top, float width, float bottom) {
        addBox(result, style, x, top, width, bottom, true, true);
    }

    private static void addBox(List<ResolvedFragment> result, BoxStyle style, float x, float top,
                               float width, float bottom, boolean first, boolean last) {
        var     border = style.border();
        boolean round  = style.cornerRadius() > 0f && first && last;

        if (round && border.isUniform()) {
            result.add(new ResolvedFragment.DrawRect(x, top, width, bottom - top, style.background(),
                border.top().color(), border.top().widthPt(), style.cornerRadius()));
            return;
        }
        if (style.background() != null) {
            result.add(new ResolvedFragment.DrawRect(x, top, width, bottom - top, style.background(),
                null, 0f, round ? style.cornerRadius() : 0f));
        }
        float right = x + width;
        if (first) addSide(result, border.top(), x, top, right, top);
        addSide(result, border.right(), right, top, right, bottom);
        if (last) addSide(result, border.bottom(), x, bottom, right, bottom);
        addSide(result, border.left(), x, top, x, bottom);
    }

    private static void addSide(List<ResolvedFragment> result, Border.BorderSide side,
                                float x1, float y1, float x2, float y2) {
        if (side != null) {
            result.add(new ResolvedFragment.DrawLine(
                x1, y1, x2, y2, side.widthPt(), side.color(), side.style()));
        }
    }
}
