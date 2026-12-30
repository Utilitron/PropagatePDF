package io.propagatepdf.api.style;

/**
 * The lines around a box, one per side. A {@code null} side has no line.
 */
public record Border(
    BorderSide top,
    BorderSide right,
    BorderSide bottom,
    BorderSide left
) {

    public static final Border NONE = new Border(null, null, null, null);

    /** The same line on all four sides. */
    public static Border all(float widthPt, Color color) {
        var side = new BorderSide(widthPt, color, BorderStyle.SOLID);
        return new Border(side, side, side, side);
    }

    /** A line on one side. */
    public static Border only(Side which, float widthPt, Color color) {
        return NONE.with(which, new BorderSide(widthPt, color, BorderStyle.SOLID));
    }

    /** This border with one side replaced. */
    public Border with(Side which, BorderSide side) {
        return switch (which) {
            case TOP    -> new Border(side, right, bottom, left);
            case RIGHT  -> new Border(top, side, bottom, left);
            case BOTTOM -> new Border(top, right, side, left);
            case LEFT   -> new Border(top, right, bottom, side);
        };
    }

    public boolean hasAny() {
        return top != null || right != null || bottom != null || left != null;
    }

    /** True when all four sides have the same line. */
    public boolean isUniform() {
        return top != null && top.equals(right) && top.equals(bottom) && top.equals(left);
    }

    public enum Side { TOP, RIGHT, BOTTOM, LEFT }

    public enum BorderStyle { SOLID, DASHED, DOTTED }

    /** The line on one side. */
    public record BorderSide(float widthPt, Color color, BorderStyle style) {
        public BorderSide {
            if (widthPt <= 0) throw new IllegalArgumentException("widthPt must be > 0");
        }
    }
}
