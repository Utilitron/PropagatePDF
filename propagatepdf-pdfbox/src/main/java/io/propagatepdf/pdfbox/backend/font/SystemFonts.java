package io.propagatepdf.pdfbox.backend.font;

import org.apache.fontbox.ttf.OpenTypeFont;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeCollection;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.fontbox.util.autodetect.FontFileFinder;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Knows which characters the TrueType fonts installed on this computer have. The fonts are read
 * once, when a document first needs one.
 */
final class SystemFonts {

    private static final System.Logger LOG = System.getLogger(SystemFonts.class.getName());

    /**
     * An installed font.
     *
     * @param nameInCollection  name of the font in a {@code .ttc} file; {@code null} for a file
     *                          with one font
     */
    record InstalledFont(File file, String nameInCollection, BitSet characters) {}

    private static final class Index {
        static final List<InstalledFont> FONTS = readAll();
    }

    private SystemFonts() {}

    /** Returns the fonts that have a character, the most suitable first. */
    static List<InstalledFont> withCharacter(int codePoint) {
        return Index.FONTS.stream().filter(font -> font.characters().get(codePoint)).toList();
    }

    private static List<InstalledFont> readAll() {
        long start = System.nanoTime();
        var  fonts = new ArrayList<InstalledFont>();
        for (var uri : new FontFileFinder().find()) {
            var    file = new File(uri);
            String name = file.getName().toLowerCase(Locale.ROOT);
            try {
                if (name.endsWith(".ttf"))      fonts.add(read(file));
                else if (name.endsWith(".ttc")) readCollection(file, fonts);
            } catch (IOException | RuntimeException e) {
                LOG.log(System.Logger.Level.DEBUG, "Skipped font {0}: {1}", file, e.getMessage());
            }
        }
        fonts.removeIf(font -> font == null || font.characters().isEmpty());
        fonts.sort(Comparator.comparingInt((InstalledFont font) -> unsuitability(font.file()))
            .thenComparing(font -> font.file().getPath()));
        LOG.log(System.Logger.Level.DEBUG, "Read {0} installed fonts in {1} ms",
            fonts.size(), (System.nanoTime() - start) / 1_000_000);
        return List.copyOf(fonts);
    }

    private static InstalledFont read(File file) throws IOException {
        try (var font = new TTFParser().parse(new RandomAccessReadBufferedFile(file))) {
            return new InstalledFont(file, null, charactersOf(font));
        }
    }

    private static void readCollection(File file, List<InstalledFont> fonts) throws IOException {
        try (var collection = new TrueTypeCollection(file)) {
            collection.processAllFonts(font ->
                fonts.add(new InstalledFont(file, font.getName(), charactersOf(font))));
        }
    }

    private static BitSet charactersOf(TrueTypeFont font) throws IOException {
        var characters = new BitSet();
        // PDFBox can only store fonts with TrueType outlines, not PostScript ones or color pictures
        if (font instanceof OpenTypeFont openType && openType.isPostScript()) return characters;
        if (font.getGlyph() == null) return characters;

        var cmap = font.getUnicodeCmapLookup();
        for (int glyph = 1; glyph < font.getNumberOfGlyphs(); glyph++) {
            var codes = cmap.getCharCodes(glyph);
            if (codes != null) codes.forEach(characters::set);
        }
        return characters;
    }

    /** Prefers plain fonts for running text over bold, slanted, narrow and typewriter ones. */
    private static int unsuitability(File file) {
        String name  = file.getName().toLowerCase(Locale.ROOT);
        int    score = 0;
        for (var word : List.of("bold", "black", "italic", "oblique", "light", "thin")) {
            if (name.contains(word)) score += 4;
        }
        for (var word : List.of("condensed", "narrow", "mono", "serif", "math")) {
            if (name.contains(word) && !name.contains("sansserif")) score += 1;
        }
        return score;
    }
}
