package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;

import java.util.List;
import java.util.function.Consumer;

/**
 * Spreads content over pages that stands side by side and is taller than a page. The content is
 * laid out as if the page had no end and then cut between lines of text, so that every column
 * continues on the next page.
 */
final class PageSplitter {

    private static final float TOLERANCE = 0.01f;

    private PageSplitter() {}

    /** Adds a page boundary and moves the context to the new page. */
    static void newPage(List<ResolvedFragment> result, LayoutContext ctx) {
        ctx.nextPage();
        result.add(new ResolvedFragment.PageBoundary(0f, 0f, ctx.pageSize()));
    }

    /**
     * @param fragments  the content, laid out from the context's current position
     * @param height     height of the content
     * @param pageStart  adds what each new page starts with, such as a repeated table header
     */
    static void place(List<ResolvedFragment> fragments, float height, LayoutContext ctx,
                      List<ResolvedFragment> result, Consumer<List<ResolvedFragment>> pageStart) {
        float from = ctx.pageY();
        float end  = from + height;

        if (!ctx.atPageTop() && cutBefore(fragments, from, from + ctx.remainingHeight())
                                <= firstLineTop(fragments)) {
            newPage(result, ctx);
            pageStart.accept(result);
        }
        while (true) {
            float limit = from + Math.max(ctx.remainingHeight(), 1f);
            float cut   = end <= limit + TOLERANCE ? end : cutBefore(fragments, from, limit);
            float shift = ctx.pageY() - from;
            for (var fragment : fragments) addPart(result, fragment, from, cut, shift, cut == end);
            ctx.advanceCursor(cut - from);
            if (cut == end) return;

            from = cut;
            newPage(result, ctx);
            pageStart.accept(result);
        }
    }

    /** Returns the lowest position up to {@code limit} that cuts through nothing that must stay whole. */
    private static float cutBefore(List<ResolvedFragment> fragments, float from, float limit) {
        float cut = limit;
        for (var fragment : fragments) {
            float top = wholeTop(fragment);
            if (top > from && top < limit && top + wholeHeight(fragment) > limit + TOLERANCE) {
                cut = Math.min(cut, top);
            }
        }
        return cut;
    }

    private static float firstLineTop(List<ResolvedFragment> fragments) {
        float top = Float.MAX_VALUE;
        for (var fragment : fragments) {
            if (!Float.isNaN(wholeTop(fragment))) top = Math.min(top, wholeTop(fragment));
        }
        return top;
    }

    /** Top of a fragment that must not be cut; not a number for the others. */
    private static float wholeTop(ResolvedFragment fragment) {
        return switch (fragment) {
            case ResolvedFragment.DrawText t   -> t.y();
            case ResolvedFragment.DrawSpans s  -> s.y();
            case ResolvedFragment.DrawImage i  -> i.y();
            case ResolvedFragment.DrawCanvas c -> c.y();
            default -> Float.NaN;
        };
    }

    private static float wholeHeight(ResolvedFragment fragment) {
        return switch (fragment) {
            case ResolvedFragment.DrawText t   -> t.height();
            case ResolvedFragment.DrawSpans s  -> s.height();
            case ResolvedFragment.DrawImage i  -> i.height();
            case ResolvedFragment.DrawCanvas c -> c.height();
            default -> 0f;
        };
    }

    /** Adds the part of a fragment that lies between two heights, moved by {@code shift}. */
    private static void addPart(List<ResolvedFragment> result, ResolvedFragment fragment,
                                float from, float to, float shift, boolean last) {
        float top = wholeTop(fragment);
        if (!Float.isNaN(top) && (top < from || (top >= to && !last))) return;

        switch (fragment) {
            case ResolvedFragment.DrawText t -> result.add(new ResolvedFragment.DrawText(
                t.x(), t.y() + shift, t.width(), t.height(), t.text(), t.style()));
            case ResolvedFragment.DrawSpans s -> result.add(new ResolvedFragment.DrawSpans(
                s.x(), s.y() + shift, s.width(), s.height(), s.spans(), s.alignment()));
            case ResolvedFragment.DrawImage i -> result.add(new ResolvedFragment.DrawImage(
                i.x(), i.y() + shift, i.width(), i.height(), i.image(), i.crop()));
            case ResolvedFragment.DrawCanvas c -> result.add(new ResolvedFragment.DrawCanvas(
                c.x(), c.y() + shift, c.width(), c.height(), c.scale(), c.drawing()));
            case ResolvedFragment.DrawRect r -> {
                float y1 = Math.max(r.y(), from);
                float y2 = Math.min(r.y() + r.height(), to);
                if (y2 > y1) result.add(new ResolvedFragment.DrawRect(
                    r.x(), y1 + shift, r.width(), y2 - y1,
                    r.fill(), r.stroke(), r.strokeWidth(), r.cornerRadius()));
            }
            case ResolvedFragment.DrawLine l -> {
                float y1 = Math.max(l.y1(), from);
                float y2 = Math.min(l.y2(), to);
                if (y2 >= y1) result.add(new ResolvedFragment.DrawLine(
                    l.x1(), y1 + shift, l.x2(), y2 + shift, l.width(), l.color(), l.style()));
            }
            case ResolvedFragment.DrawPath ignored -> throw new IllegalStateException(
                "Paths only occur inside a canvas");
            case ResolvedFragment.PageBoundary ignored -> throw new IllegalStateException(
                "Content to split must have no page boundaries");
        }
    }
}
