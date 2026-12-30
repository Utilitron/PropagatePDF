package io.propagatepdf.pdfbox.backend.font;

import io.propagatepdf.api.style.TextStyle;
import org.apache.fontbox.ttf.TrueTypeCollection;
import org.apache.fontbox.util.BoundingBox;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Finds the fonts for the texts of one document.
 *
 * <p>A family is looked up among the registered fonts, then the 14 standard fonts, then the
 * classpath: a name ending in {@code .ttf} is a resource path, and any other name is looked up as
 * {@code /fonts/<family>.ttf}, with {@code -Bold}, {@code -Italic} or {@code -BoldItalic} before
 * the extension for other styles. Helvetica stands in for an unknown family.
 *
 * <p>Characters that the font doesn't have come from the registered fallback fonts or an
 * installed font. A character that no font has becomes a question mark.
 */
public final class FontLoader {

    private static final System.Logger LOG = System.getLogger(FontLoader.class.getName());

    /** A piece of text that one font can write. */
    public record Run(PDFont font, String text) {}

    private record FontKey(String family, boolean bold, boolean italic) {}

    private record CharacterKey(FontKey font, int codePoint) {}

    /** What to write for a character: another text when no font has it. */
    private record Glyph(PDFont font, String text) {}

    private final PDDocument   document;
    private final FontRegistry registry;
    private final Map<FontKey, PDFont>                   fonts       = new HashMap<>();
    private final Map<SystemFonts.InstalledFont, PDFont> systemFonts = new IdentityHashMap<>();
    private final Map<CharacterKey, Glyph>               glyphs      = new HashMap<>();

    public FontLoader(PDDocument document, FontRegistry registry) {
        this.document = document;
        this.registry = registry;
    }

    /** Returns the font of a style; never null. */
    public PDFont fontFor(TextStyle style) {
        return fontFor(keyOf(style));
    }

    /** Splits a text into pieces by the font that can write them. */
    public List<Run> runs(String text, TextStyle style) {
        var    key     = keyOf(style);
        var    runs    = new ArrayList<Run>();
        var    current = new StringBuilder();
        PDFont font    = null;
        for (int c : text.codePoints().toArray()) {
            var glyph = glyphs.computeIfAbsent(new CharacterKey(key, c), this::glyphFor);
            if (glyph.text().isEmpty()) continue;
            if (glyph.font() != font && !current.isEmpty()) {
                runs.add(new Run(font, current.toString()));
                current.setLength(0);
            }
            font = glyph.font();
            current.append(glyph.text());
        }
        if (!current.isEmpty()) runs.add(new Run(font, current.toString()));
        return runs;
    }

    /** Width of a text in points, including letter spacing. */
    public float widthOf(String text, TextStyle style) {
        float width = 0f;
        for (var run : runs(text, style)) width += widthOf(run, style);
        return width;
    }

    public float widthOf(Run run, TextStyle style) {
        try {
            return run.font().getStringWidth(run.text()) / 1000f * style.fontSize()
                 + run.text().codePointCount(0, run.text().length()) * style.letterSpacing();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not measure a text in " + run.font().getName(), e);
        }
    }

    /**
     * Distance from the top of a line to its baseline, in points. The room that the style's line
     * height adds is shared between the top and the bottom.
     */
    public float ascent(TextStyle style) {
        var   font  = fontFor(style);
        float added = lineHeight(style) - heightPerMille(font) / 1000f * style.fontSize();
        return ascentPerMille(font) / 1000f * style.fontSize() + added / 2;
    }

    /** Height of a line in points. */
    public float lineHeight(TextStyle style) {
        return heightPerMille(fontFor(style)) / 1000f * style.fontSize() * style.lineHeight();
    }

    private static float heightPerMille(PDFont font) {
        return ascentPerMille(font) + descentPerMille(font);
    }

    private static float ascentPerMille(PDFont font) {
        return font instanceof PDType0Font
            ? font.getFontDescriptor().getAscent() : boundingBox(font).getUpperRightY();
    }

    private static float descentPerMille(PDFont font) {
        return font instanceof PDType0Font
            ? Math.abs(font.getFontDescriptor().getDescent()) : -boundingBox(font).getLowerLeftY();
    }

    private static BoundingBox boundingBox(PDFont font) {
        try {
            return font.getBoundingBox();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the size of font " + font.getName(), e);
        }
    }

    private static FontKey keyOf(TextStyle style) {
        return new FontKey(style.fontFamily(),
            FontRegistry.isBold(style.weight()), FontRegistry.isItalic(style.slant()));
    }

    private PDFont fontFor(FontKey key) {
        var font = fonts.get(key);
        if (font == null) {
            font = load(key);
            fonts.put(key, font);
        }
        return font;
    }

    private Glyph glyphFor(CharacterKey key) {
        int    c         = key.codePoint();
        String character = Character.toString(c);
        PDFont font      = fontFor(key.font());
        if (canWrite(font, character)) return new Glyph(font, character);

        if (Character.isWhitespace(c) || Character.isSpaceChar(c)) return new Glyph(font, " ");
        if (isInvisible(c)) return new Glyph(font, "");
        if (c == '\u2011' && canWrite(font, "-")) return new Glyph(font, "-");

        for (var family : registry.fallbacks()) {
            var fallback = fontFor(new FontKey(family, key.font().bold(), key.font().italic()));
            if (canWrite(fallback, character)) return new Glyph(fallback, character);
        }
        if (registry.usesSystemFonts()) {
            for (var installed : SystemFonts.withCharacter(c)) {
                var fallback = load(installed);
                if (fallback != null && canWrite(fallback, character)) return new Glyph(fallback, character);
            }
        }
        LOG.log(System.Logger.Level.WARNING, "No font has the character {0} (U+{1}). It is printed as ''?''.",
            character, String.format("%04X", c));
        return new Glyph(font, canWrite(font, "?") ? "?" : "");
    }

    /** Joiners, direction marks and the like, which have no shape of their own. */
    private static boolean isInvisible(int codePoint) {
        return switch (Character.getType(codePoint)) {
            case Character.CONTROL, Character.FORMAT -> true;
            default -> codePoint >= 0xFE00 && codePoint <= 0xFE0F;
        };
    }

    private static boolean canWrite(PDFont font, String character) {
        try {
            font.encode(character);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    private PDFont load(FontKey key) {
        byte[] registered = registry.find(key.family(), key.bold(), key.italic());
        if (registered != null) {
            try (var in = new ByteArrayInputStream(registered)) {
                return PDType0Font.load(document, in);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not use the font registered as " + key.family(), e);
            }
        }
        var standard = standardFont(key);
        if (standard != null) return standard;

        var resource = resourceFont(key);
        if (resource != null) return resource;

        LOG.log(System.Logger.Level.WARNING,
            "Font family ''{0}'' not found; using Helvetica", key.family());
        return new PDType1Font(helvetica(key.bold(), key.italic()));
    }

    private static PDFont standardFont(FontKey key) {
        boolean bold   = key.bold();
        boolean italic = key.italic();
        FontName name = switch (key.family().toLowerCase(Locale.ROOT)) {
            case "helvetica", "arial", "sans-serif" -> helvetica(bold, italic);
            case "times", "times new roman", "times roman", "times-roman", "serif" ->
                  bold && italic ? FontName.TIMES_BOLD_ITALIC
                : bold           ? FontName.TIMES_BOLD
                : italic         ? FontName.TIMES_ITALIC
                :                  FontName.TIMES_ROMAN;
            case "courier", "courier new", "monospace" ->
                  bold && italic ? FontName.COURIER_BOLD_OBLIQUE
                : bold           ? FontName.COURIER_BOLD
                : italic         ? FontName.COURIER_OBLIQUE
                :                  FontName.COURIER;
            case "symbol"       -> FontName.SYMBOL;
            case "zapfdingbats" -> FontName.ZAPF_DINGBATS;
            default             -> null;
        };
        return name == null ? null : new PDType1Font(name);
    }

    private static FontName helvetica(boolean bold, boolean italic) {
        return bold && italic ? FontName.HELVETICA_BOLD_OBLIQUE
             : bold           ? FontName.HELVETICA_BOLD
             : italic         ? FontName.HELVETICA_OBLIQUE
             :                  FontName.HELVETICA;
    }

    private PDFont resourceFont(FontKey key) {
        if (key.family().toLowerCase(Locale.ROOT).endsWith(".ttf")) return resourceFont(key.family());

        String style = (key.bold() ? "Bold" : "") + (key.italic() ? "Italic" : "");
        PDFont font  = style.isEmpty() ? null : resourceFont("/fonts/" + key.family() + "-" + style + ".ttf");
        return font != null ? font : resourceFont("/fonts/" + key.family() + ".ttf");
    }

    private PDFont resourceFont(String path) {
        try (InputStream in = openResource(path)) {
            return in == null ? null : PDType0Font.load(document, in);
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Could not load font {0}: {1}", path, e.getMessage());
            return null;
        }
    }

    private static InputStream openResource(String path) {
        var in     = FontLoader.class.getResourceAsStream(path.startsWith("/") ? path : "/" + path);
        var loader = Thread.currentThread().getContextClassLoader();
        return in != null || loader == null
            ? in : loader.getResourceAsStream(path.startsWith("/") ? path.substring(1) : path);
    }

    /** Returns an installed font, or {@code null} when it can't be stored in a document. */
    private PDFont load(SystemFonts.InstalledFont installed) {
        if (systemFonts.containsKey(installed)) return systemFonts.get(installed);
        PDFont font = null;
        try {
            if (installed.nameInCollection() == null) {
                font = PDType0Font.load(document, installed.file());
            } else {
                var trueType = new TrueTypeCollection(installed.file()).getFontByName(installed.nameInCollection());
                document.registerTrueTypeFontForClosing(trueType);
                font = PDType0Font.load(document, trueType, true);
            }
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.DEBUG, "Can''t use font {0}: {1}", installed.file(), e.getMessage());
        }
        systemFonts.put(installed, font);
        return font;
    }
}
