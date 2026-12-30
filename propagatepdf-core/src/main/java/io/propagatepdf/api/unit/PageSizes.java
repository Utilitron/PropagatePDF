package io.propagatepdf.api.unit;

/**
 * The usual page sizes, upright. Use {@code PageSizes.A4.landscape()} to turn one sideways.
 */
public final class PageSizes {

    public static final PageSize A3     = new PageSize(841.89f, 1190.55f, "A3");
    public static final PageSize A4     = new PageSize(595.28f,  841.89f, "A4");
    public static final PageSize A5     = new PageSize(419.53f,  595.28f, "A5");

    public static final PageSize LETTER = new PageSize(612f,    792f,    "Letter");
    public static final PageSize LEGAL  = new PageSize(612f,   1008f,    "Legal");
    public static final PageSize TABLOID= new PageSize(792f,   1224f,    "Tabloid");

    public static final PageSize DL     = new PageSize(311.81f, 623.62f, "DL");

    private PageSizes() {}
}
