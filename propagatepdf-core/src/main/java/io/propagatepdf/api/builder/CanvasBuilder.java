package io.propagatepdf.api.builder;

import io.propagatepdf.api.style.Border.BorderStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.model.element.CanvasElement;
import io.propagatepdf.model.geometry.Point;
import io.propagatepdf.model.geometry.ResolvedFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws lines, shapes and texts at positions of your choice.
 *
 * <p>Positions are in points from the top left corner of the canvas: x grows to the right and y
 * grows downwards. Later shapes cover earlier ones, and nothing is cut off at the edges. A canvas
 * larger than the room on the page is made smaller as a whole.
 */
public final class CanvasBuilder {

    private final float width;
    private final float height;
    private final List<ResolvedFragment> drawing = new ArrayList<>();

    CanvasBuilder(float width, float height) {
        this.width  = width;
        this.height = height;
    }

    public float width()  { return width; }
    public float height() { return height; }

    /** Draws a filled rectangle. */
    public CanvasBuilder rect(float x, float y, float width, float height, Color fill) {
        return rect(x, y, width, height, fill, null, 0f);
    }

    /**
     * Draws a rectangle.
     *
     * @param fill    {@code null} for none
     * @param stroke  color of the outline; {@code null} for none
     */
    public CanvasBuilder rect(float x, float y, float width, float height,
                              Color fill, Color stroke, float strokeWidth) {
        drawing.add(new ResolvedFragment.DrawRect(x, y, width, height, fill, stroke, strokeWidth, 0f));
        return this;
    }

    public CanvasBuilder line(float x1, float y1, float x2, float y2, float strokeWidth, Color color) {
        return line(x1, y1, x2, y2, strokeWidth, color, BorderStyle.SOLID);
    }

    public CanvasBuilder line(float x1, float y1, float x2, float y2, float strokeWidth, Color color,
                              BorderStyle style) {
        drawing.add(new ResolvedFragment.DrawLine(x1, y1, x2, y2, strokeWidth, color, style));
        return this;
    }

    /** Draws a line through at least two points. */
    public CanvasBuilder polyline(List<Point> points, float strokeWidth, Color color) {
        drawing.add(new ResolvedFragment.DrawPath(points, false, null, color, strokeWidth));
        return this;
    }

    /** Draws a filled shape with at least three corners. */
    public CanvasBuilder polygon(List<Point> points, Color fill) {
        return polygon(points, fill, null, 0f);
    }

    /**
     * Draws a shape with at least three corners.
     *
     * @param fill    {@code null} for none
     * @param stroke  color of the outline; {@code null} for none
     */
    public CanvasBuilder polygon(List<Point> points, Color fill, Color stroke, float strokeWidth) {
        if (points.size() < 3) throw new IllegalArgumentException("A polygon needs at least 3 points");
        drawing.add(new ResolvedFragment.DrawPath(points, true, fill, stroke, strokeWidth));
        return this;
    }

    /**
     * Writes one line of text.
     *
     * @param x      where the text starts, or its middle or end when the style is aligned to the
     *               center or the right
     * @param y      the baseline, on which the letters stand
     * @param style  font, size, color and alignment, such as
     *               {@code TextStyle.CAPTION.withSize(8).center()}
     */
    public CanvasBuilder text(String text, float x, float y, TextStyle style) {
        drawing.add(new ResolvedFragment.DrawText(x, y, 0f, 0f, text, style));
        return this;
    }

    CanvasElement build() {
        return new CanvasElement(width, height, drawing);
    }
}
