package io.propagatepdf.pdfbox.backend.font;

import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.engine.layout.FontMetrics;

/** Measures text with the fonts that a document is written in. */
public final class PdfBoxFontMetrics implements FontMetrics {

    private final FontLoader fontLoader;

    public PdfBoxFontMetrics(FontLoader fontLoader) {
        this.fontLoader = fontLoader;
    }

    @Override
    public float stringWidth(String text, TextStyle style) {
        return fontLoader.widthOf(text, style);
    }

    @Override
    public float lineHeight(TextStyle style) {
        return fontLoader.lineHeight(style);
    }

    @Override
    public float ascent(TextStyle style) {
        return fontLoader.ascent(style);
    }
}
