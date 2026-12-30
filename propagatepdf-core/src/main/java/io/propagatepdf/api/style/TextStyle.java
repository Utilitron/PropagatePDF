package io.propagatepdf.api.style;

/**
 * Font, size, color and alignment of a text.
 *
 * @param lineHeight     factor for the height of a line; 1 sets lines close together
 * @param letterSpacing  extra space after each character, in points
 */
public record TextStyle(
    String      fontFamily,
    float       fontSize,
    FontWeight  weight,
    FontSlant   slant,
    Color       color,
    Alignment   alignment,
    float       lineHeight,
    float       letterSpacing
) {

    public static final TextStyle BODY = builder()
        .fontFamily("Helvetica")
        .fontSize(11f)
        .color(Color.GRAY_800)
        .lineHeight(1.45f)
        .build();

    public static final TextStyle HEADING_1 = builder()
        .fontFamily("Helvetica")
        .fontSize(24f)
        .weight(FontWeight.BOLD)
        .color(Color.BLACK)
        .lineHeight(1.2f)
        .build();

    public static final TextStyle HEADING_2 = builder()
        .fontFamily("Helvetica")
        .fontSize(18f)
        .weight(FontWeight.BOLD)
        .color(Color.BLACK)
        .lineHeight(1.25f)
        .build();

    public static final TextStyle CAPTION = builder()
        .fontFamily("Helvetica")
        .fontSize(9f)
        .color(Color.GRAY_50)
        .lineHeight(1.4f)
        .build();

    public static final TextStyle TABLE_HEADER = builder()
        .fontFamily("Helvetica")
        .fontSize(10f)
        .weight(FontWeight.BOLD)
        .color(Color.GRAY_800)
        .lineHeight(1.3f)
        .build();

    public TextStyle withSize(float pt)               { return toBuilder().fontSize(pt).build(); }
    public TextStyle withColor(Color c)               { return toBuilder().color(c).build(); }
    public TextStyle withWeight(FontWeight w)         { return toBuilder().weight(w).build(); }
    public TextStyle withAlignment(Alignment a)       { return toBuilder().alignment(a).build(); }
    public TextStyle withLineHeight(float lh)         { return toBuilder().lineHeight(lh).build(); }
    public TextStyle bold()                           { return withWeight(FontWeight.BOLD); }
    public TextStyle italic()                         { return toBuilder().slant(FontSlant.ITALIC).build(); }
    public TextStyle right()                          { return withAlignment(Alignment.RIGHT); }
    public TextStyle center()                         { return withAlignment(Alignment.CENTER); }

    public static Builder builder() { return new Builder(); }
    public Builder toBuilder() {
        return new Builder()
            .fontFamily(fontFamily).fontSize(fontSize).weight(weight).slant(slant)
            .color(color).alignment(alignment).lineHeight(lineHeight).letterSpacing(letterSpacing);
    }

    public static final class Builder {
        private String     fontFamily    = "Helvetica";
        private float      fontSize      = 11f;
        private FontWeight weight        = FontWeight.REGULAR;
        private FontSlant  slant         = FontSlant.NORMAL;
        private Color      color         = Color.BLACK;
        private Alignment  alignment     = Alignment.LEFT;
        private float      lineHeight    = 1.4f;
        private float      letterSpacing = 0f;

        public Builder fontFamily(String v)    { fontFamily    = v; return this; }
        public Builder fontSize(float v)       { fontSize      = v; return this; }
        public Builder weight(FontWeight v)    { weight        = v; return this; }
        public Builder slant(FontSlant v)      { slant         = v; return this; }
        public Builder color(Color v)          { color         = v; return this; }
        public Builder alignment(Alignment v)  { alignment     = v; return this; }
        public Builder lineHeight(float v)     { lineHeight    = v; return this; }
        public Builder letterSpacing(float v)  { letterSpacing = v; return this; }

        public TextStyle build() {
            return new TextStyle(fontFamily, fontSize, weight, slant,
                                 color, alignment, lineHeight, letterSpacing);
        }
    }

    public enum FontWeight { THIN, LIGHT, REGULAR, MEDIUM, SEMI_BOLD, BOLD, EXTRA_BOLD, BLACK }
    public enum FontSlant  { NORMAL, ITALIC, OBLIQUE }
    public enum Alignment  { LEFT, CENTER, RIGHT, JUSTIFY }
}
