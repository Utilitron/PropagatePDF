package io.propagatepdf.model.geometry;

/**
 * Padding or margin on the four sides of a box, in points.
 */
public record Insets(float top, float right, float bottom, float left) {

    public static final Insets ZERO = new Insets(0f, 0f, 0f, 0f);

    public Insets {
        if (top    < 0) throw new IllegalArgumentException("Insets.top must be >= 0");
        if (right  < 0) throw new IllegalArgumentException("Insets.right must be >= 0");
        if (bottom < 0) throw new IllegalArgumentException("Insets.bottom must be >= 0");
        if (left   < 0) throw new IllegalArgumentException("Insets.left must be >= 0");
    }

    /** The same on all four sides. */
    public static Insets of(float all) {
        return new Insets(all, all, all, all);
    }

    public static Insets of(float vertical, float horizontal) {
        return new Insets(vertical, horizontal, vertical, horizontal);
    }

    public static Insets of(float top, float right, float bottom, float left) {
        return new Insets(top, right, bottom, left);
    }

    public float horizontal() { return left + right; }

    public float vertical()   { return top + bottom; }
}
