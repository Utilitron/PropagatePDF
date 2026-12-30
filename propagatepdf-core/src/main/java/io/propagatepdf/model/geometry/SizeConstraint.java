package io.propagatepdf.model.geometry;

/**
 * The space an element may use, in points.
 *
 * @param heightPt  available height; {@code Float.MAX_VALUE} when there is no limit
 */
public record SizeConstraint(float widthPt, float heightPt) {

    public static SizeConstraint unbounded(float widthPt) {
        return new SizeConstraint(widthPt, Float.MAX_VALUE);
    }

    public SizeConstraint withWidth(float newWidth) {
        return new SizeConstraint(newWidth, heightPt);
    }
}
