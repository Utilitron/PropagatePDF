package io.propagatepdf.api.unit;

/**
 * The size of a page in points. {@link PageSizes} has the usual ones.
 */
public record PageSize(float widthPt, float heightPt, String name) {

    public PageSize(float widthPt, float heightPt) {
        this(widthPt, heightPt, "Custom");
    }

    public PageSize {
        if (widthPt  <= 0) throw new IllegalArgumentException("widthPt must be > 0");
        if (heightPt <= 0) throw new IllegalArgumentException("heightPt must be > 0");
    }

    /** This size turned sideways. */
    public PageSize landscape() {
        if (widthPt >= heightPt) return this;
        return new PageSize(heightPt, widthPt, name + " Landscape");
    }

    /** This size standing upright. */
    public PageSize portrait() {
        return new PageSize(
            Math.min(widthPt, heightPt),
            Math.max(widthPt, heightPt),
            name.replace(" Landscape", "")
        );
    }

    @Override
    public String toString() {
        return "%s (%.2f × %.2f pt)".formatted(name, widthPt, heightPt);
    }
}
