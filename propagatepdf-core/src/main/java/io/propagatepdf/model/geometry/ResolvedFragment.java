package io.propagatepdf.model.geometry;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.Border.BorderStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.element.TextSpan;

import java.util.List;

/**
 * A drawing command with its final position, which a
 * {@link io.propagatepdf.api.RenderingBackend} carries out.
 *
 * <p>Coordinates are in points from the top left corner of the page and y grows downwards.
 */
public sealed interface ResolvedFragment {

    /**
     * A line of text in one style.
     *
     * @param width  width of the line's box; the style's alignment places the text inside it
     */
    record DrawText(
        float     x,
        float     y,
        float     width,
        float     height,
        String    text,
        TextStyle style
    ) implements ResolvedFragment {}

    /**
     * A line of text with several styles, which share one baseline.
     *
     * @param width  width of the line's box; the alignment places the text inside it
     */
    record DrawSpans(
        float               x,
        float               y,
        float               width,
        float               height,
        List<TextSpan>      spans,
        TextStyle.Alignment alignment
    ) implements ResolvedFragment {
        public DrawSpans {
            spans = List.copyOf(spans);
        }
    }

    /**
     * A rectangle.
     *
     * @param fill          fill color; {@code null} for none
     * @param stroke        outline color; {@code null} for none
     * @param cornerRadius  radius of rounded corners; 0 for square ones
     */
    record DrawRect(
        float x,
        float y,
        float width,
        float height,
        Color fill,
        Color stroke,
        float strokeWidth,
        float cornerRadius
    ) implements ResolvedFragment {}

    /** A straight line. */
    record DrawLine(
        float       x1,
        float       y1,
        float       x2,
        float       y2,
        float       width,
        Color       color,
        BorderStyle style
    ) implements ResolvedFragment {
        public DrawLine(float x1, float y1, float x2, float y2, float width, Color color) {
            this(x1, y1, x2, y2, width, color, BorderStyle.SOLID);
        }
    }

    /**
     * Points joined by straight lines.
     *
     * @param closed  whether the last point is joined to the first
     * @param fill    fill color; {@code null} for none
     * @param stroke  line color; {@code null} for none
     */
    record DrawPath(
        List<Point> points,
        boolean     closed,
        Color       fill,
        Color       stroke,
        float       strokeWidth
    ) implements ResolvedFragment {
        public DrawPath {
            if (points.size() < 2) throw new IllegalArgumentException("A path needs at least 2 points");
            points = List.copyOf(points);
        }
    }

    /**
     * An image.
     *
     * @param crop  when {@code true}, the image keeps its proportions, fills the box and loses
     *              what sticks out; when {@code false}, it is stretched to the box
     */
    record DrawImage(
        float   x,
        float   y,
        float   width,
        float   height,
        Image   image,
        boolean crop
    ) implements ResolvedFragment {}

    /**
     * A drawing with its own coordinates, which start at the top left corner of its box.
     *
     * @param scale  factor from the drawing's coordinates to points on the page
     */
    record DrawCanvas(
        float                  x,
        float                  y,
        float                  width,
        float                  height,
        float                  scale,
        List<ResolvedFragment> drawing
    ) implements ResolvedFragment {
        public DrawCanvas {
            drawing = List.copyOf(drawing);
        }
    }

    /**
     * Marks where a new page starts. The
     * {@link io.propagatepdf.engine.paginator.FragmentSlicer} cuts the document here, so no
     * finished page contains one.
     *
     * @param pageSize  size of the new page; {@code null} for the size of the first page
     */
    record PageBoundary(float x, float y, PageSize pageSize) implements ResolvedFragment {}
}
