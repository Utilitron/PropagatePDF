package io.propagatepdf.api.style;

import io.propagatepdf.model.geometry.Insets;

/**
 * Background, border and spacing of a box, such as a column, a row or a table cell.
 *
 * @param background    fill color; {@code null} for none
 * @param border        lines around the box
 * @param padding       space between the border and the content
 * @param margin        space outside the border
 * @param cornerRadius  radius of rounded corners; 0 for square ones
 */
public record BoxStyle(
    Color  background,
    Border border,
    Insets padding,
    Insets margin,
    float  cornerRadius
) {

    public static final BoxStyle NONE =
        new BoxStyle(null, Border.NONE, Insets.ZERO, Insets.ZERO, 0f);

    public BoxStyle {
        if (border  == null) border  = Border.NONE;
        if (padding == null) padding = Insets.ZERO;
        if (margin  == null) margin  = Insets.ZERO;
    }

    /** True when the box itself draws something. */
    public boolean isVisible() {
        return background != null || border.hasAny();
    }

    /** Width left for the content. */
    public float innerWidth(float availableWidth) {
        return Math.max(availableWidth - padding.horizontal() - margin.horizontal(), 0f);
    }

    /** Height that the padding and the margin add to the content. */
    public float verticalOverhead() {
        return padding.vertical() + margin.vertical();
    }

    public static Builder builder() { return new Builder(); }

    /** A builder that starts from this style. */
    public Builder toBuilder() {
        return new Builder()
            .background(background)
            .border(border)
            .padding(padding)
            .margin(margin)
            .cornerRadius(cornerRadius);
    }

    public static final class Builder {
        private Color  background   = null;
        private Border border       = Border.NONE;
        private Insets padding      = Insets.ZERO;
        private Insets margin       = Insets.ZERO;
        private float  cornerRadius = 0f;

        public Builder background(Color c)       { background   = c;  return this; }
        public Builder border(Border b)          { border       = b;  return this; }
        public Builder padding(Insets i)         { padding      = i;  return this; }
        public Builder padding(float all)        { return padding(Insets.of(all)); }
        public Builder margin(Insets i)          { margin       = i;  return this; }
        public Builder margin(float all)         { return margin(Insets.of(all)); }
        public Builder cornerRadius(float r)     { cornerRadius = r;  return this; }

        /** Sets the line on one side and keeps the others. */
        public Builder border(Border.Side side, float widthPt, Color color) {
            border = border.with(side,
                new Border.BorderSide(widthPt, color, Border.BorderStyle.SOLID));
            return this;
        }

        public BoxStyle build() {
            return new BoxStyle(background, border, padding, margin, cornerRadius);
        }
    }
}
