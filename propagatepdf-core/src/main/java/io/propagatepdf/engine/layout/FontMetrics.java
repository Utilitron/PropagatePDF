package io.propagatepdf.engine.layout;

import io.propagatepdf.api.style.TextStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Measures text for the layout engine, in points. A backend implements it with the sizes of its
 * real fonts.
 */
public interface FontMetrics {

    /** Width of the text in the given style, including letter spacing. */
    float stringWidth(String text, TextStyle style);

    /** Height of a line, including the style's {@code lineHeight} factor. */
    float lineHeight(TextStyle style);

    /** Distance from the top of a line to the baseline that the letters stand on. */
    float ascent(TextStyle style);

    /**
     * Breaks {@code text} into lines no wider than {@code maxWidthPt}. It breaks at spaces and
     * line breaks, and inside a word only when the word is wider than a whole line.
     *
     * @return the lines; never empty
     */
    default List<String> wrapLines(String text, TextStyle style, float maxWidthPt) {
        var lines = new ArrayList<String>();

        for (var paragraph : text.split("\n", -1)) {
            if (paragraph.isBlank()) {
                lines.add("");
                continue;
            }

            var words = paragraph.split(" ", -1);
            var current = new StringBuilder();

            for (var word : words) {
                var candidate = current.isEmpty() ? word : current + " " + word;
                if (stringWidth(candidate, style) <= maxWidthPt) {
                    if (!current.isEmpty()) current.append(' ');
                    current.append(word);
                } else {
                    if (!current.isEmpty()) lines.add(current.toString());
                    current = new StringBuilder(breakWord(word, style, maxWidthPt, lines));
                }
            }
            if (!current.isEmpty()) lines.add(current.toString());
        }

        return lines.isEmpty() ? List.of("") : lines;
    }

    /**
     * Cuts a word that is wider than the line into pieces that fit, adds all but the last
     * piece to {@code lines} and returns the last one.
     */
    private String breakWord(String word, TextStyle style, float maxWidthPt, List<String> lines) {
        while (word.codePointCount(0, word.length()) > 1 && stringWidth(word, style) > maxWidthPt) {
            int end = word.offsetByCodePoints(0, 1);
            while (end < word.length()) {
                int next = word.offsetByCodePoints(end, 1);
                if (stringWidth(word.substring(0, next), style) > maxWidthPt) break;
                end = next;
            }
            if (end == word.length()) break;
            lines.add(word.substring(0, end));
            word = word.substring(end);
        }
        return word;
    }

    /** Rough estimates that need no font: every letter is half as wide as the font is high. */
    static FontMetrics stub() {
        return new FontMetrics() {
            @Override
            public float stringWidth(String text, TextStyle style) {
                return text.length() * (style.fontSize() * 0.5f + style.letterSpacing());
            }
            @Override
            public float lineHeight(TextStyle style) {
                return style.fontSize() * style.lineHeight();
            }
            @Override
            public float ascent(TextStyle style) {
                return style.fontSize() * 0.8f;
            }
        };
    }
}
