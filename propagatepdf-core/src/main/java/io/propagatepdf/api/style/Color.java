package io.propagatepdf.api.style;

/**
 * A color of red, green, blue and opacity, each from 0 to 1.
 */
public record Color(float r, float g, float b, float a) {

    public static final Color BLACK       = new Color(0f,    0f,    0f,    1f);
    public static final Color WHITE       = new Color(1f,    1f,    1f,    1f);
    public static final Color TRANSPARENT = new Color(0f,    0f,    0f,    0f);
    public static final Color GRAY_50     = new Color(0.502f,0.502f,0.502f,1f);
    public static final Color GRAY_200    = new Color(0.878f,0.878f,0.878f,1f);
    public static final Color GRAY_800    = new Color(0.122f,0.122f,0.122f,1f);

    public Color {
        checkRange("r", r); checkRange("g", g);
        checkRange("b", b); checkRange("a", a);
    }

    /** Full opacity, float components in [0, 1]. */
    public static Color fromRgb(float r, float g, float b) {
        return new Color(r, g, b, 1f);
    }

    /** Full opacity, integer components in [0, 255]. */
    public static Color fromRgb(int r, int g, int b) {
        return fromRgb(r / 255f, g / 255f, b / 255f);
    }

    /**
     * Parses a CSS-style hex string.
     * Accepts {@code #RGB}, {@code #RRGGBB} and {@code #RRGGBBAA}.
     */
    public static Color fromHex(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        return switch (h.length()) {
            case 3 -> fromRgb(
                Integer.parseInt(h.substring(0, 1).repeat(2), 16),
                Integer.parseInt(h.substring(1, 2).repeat(2), 16),
                Integer.parseInt(h.substring(2, 3).repeat(2), 16)
            );
            case 6 -> fromRgb(
                Integer.parseInt(h.substring(0, 2), 16),
                Integer.parseInt(h.substring(2, 4), 16),
                Integer.parseInt(h.substring(4, 6), 16)
            );
            case 8 -> new Color(
                Integer.parseInt(h.substring(0, 2), 16) / 255f,
                Integer.parseInt(h.substring(2, 4), 16) / 255f,
                Integer.parseInt(h.substring(4, 6), 16) / 255f,
                Integer.parseInt(h.substring(6, 8), 16) / 255f
            );
            default -> throw new IllegalArgumentException("Invalid hex color: " + hex);
        };
    }

    /** Returns a copy with the given alpha (0 = transparent, 1 = opaque). */
    public Color withAlpha(float newAlpha) {
        return new Color(r, g, b, newAlpha);
    }

    public boolean isTransparent() {
        return a == 0f;
    }

    private static void checkRange(String name, float v) {
        if (v < 0f || v > 1f)
            throw new IllegalArgumentException("Color component " + name + " must be in [0,1], got: " + v);
    }
}
