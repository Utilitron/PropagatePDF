package io.propagatepdf.pdfbox.backend.font;

import io.propagatepdf.api.style.TextStyle.FontSlant;
import io.propagatepdf.api.style.TextStyle.FontWeight;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The fonts that documents may use besides the 14 that every PDF viewer has.
 *
 * <pre>{@code
 * var backend = new PdfBoxBackend();
 * backend.fonts()
 *     .register("Brand", Files.readAllBytes(Path.of("Brand-Regular.ttf")))
 *     .register("Brand", FontWeight.BOLD, FontSlant.NORMAL, Files.readAllBytes(Path.of("Brand-Bold.ttf")))
 *     .register("Noto Sans SC", Files.readAllBytes(Path.of("NotoSansSC-Regular.ttf")))
 *     .fallback("Noto Sans SC");
 * }</pre>
 *
 * <p>Fonts must be TrueType files ({@code .ttf}). Only the characters a document uses are stored
 * in it.
 */
public final class FontRegistry {

    private record Key(String family, boolean bold, boolean italic) {}

    private final Map<Key, byte[]> fonts     = new ConcurrentHashMap<>();
    private final List<String>     fallbacks = new CopyOnWriteArrayList<>();
    private volatile boolean       systemFonts = true;

    /** Adds the regular font of a family. It also serves for the styles that aren't registered. */
    public FontRegistry register(String family, byte[] trueTypeFont) {
        return register(family, FontWeight.REGULAR, FontSlant.NORMAL, trueTypeFont);
    }

    /** Adds the font for one style of a family. Weights from semi-bold up count as bold. */
    public FontRegistry register(String family, FontWeight weight, FontSlant slant, byte[] trueTypeFont) {
        fonts.put(new Key(normalize(family), isBold(weight), isItalic(slant)), trueTypeFont.clone());
        return this;
    }

    /**
     * Uses a registered family for characters that a text's own font doesn't have. Families are
     * tried in the order they were added.
     */
    public FontRegistry fallback(String family) {
        fallbacks.add(family);
        return this;
    }

    /**
     * Sets whether to look in the computer's own fonts for characters that no other font has.
     * This is on by default. The result then depends on the fonts of the computer.
     */
    public FontRegistry useSystemFonts(boolean use) {
        systemFonts = use;
        return this;
    }

    List<String> fallbacks()   { return fallbacks; }
    boolean usesSystemFonts()  { return systemFonts; }

    /** Returns the closest font of a family, or {@code null} when the family is unknown. */
    byte[] find(String family, boolean bold, boolean italic) {
        String name = normalize(family);
        byte[] font = fonts.get(new Key(name, bold, italic));
        if (font == null && italic) font = fonts.get(new Key(name, bold, false));
        if (font == null && bold)   font = fonts.get(new Key(name, false, italic));
        if (font == null)           font = fonts.get(new Key(name, false, false));
        return font;
    }

    static boolean isBold(FontWeight weight) {
        return weight.compareTo(FontWeight.SEMI_BOLD) >= 0;
    }

    static boolean isItalic(FontSlant slant) {
        return slant != FontSlant.NORMAL;
    }

    private static String normalize(String family) {
        return family.toLowerCase(Locale.ROOT);
    }
}
