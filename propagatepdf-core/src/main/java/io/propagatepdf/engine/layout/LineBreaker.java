package io.propagatepdf.engine.layout;

import io.propagatepdf.model.element.TextSpan;

import java.util.ArrayList;
import java.util.List;

/**
 * Breaks a text whose parts may have different styles into lines.
 */
public final class LineBreaker {

    /**
     * One line of text.
     *
     * @param spans            the parts of the line; never empty
     * @param endsParagraph    true when the text breaks here by itself, not for lack of room
     */
    public record Line(List<TextSpan> spans, boolean endsParagraph) {

        public float height(FontMetrics metrics) {
            float height = 0f;
            for (var span : spans) height = Math.max(height, metrics.lineHeight(span.style()));
            return height;
        }
    }

    private final FontMetrics metrics;
    private final float       maxWidth;
    private final List<Line>  lines = new ArrayList<>();

    private List<TextSpan> line   = new ArrayList<>();
    private List<TextSpan> spaces = new ArrayList<>();
    private List<TextSpan> word   = new ArrayList<>();

    private LineBreaker(FontMetrics metrics, float maxWidth) {
        this.metrics  = metrics;
        this.maxWidth = maxWidth;
    }

    public static List<Line> breakLines(List<TextSpan> spans, FontMetrics metrics, float maxWidth) {
        var breaker = new LineBreaker(metrics, maxWidth);
        for (var paragraph : paragraphs(spans)) {
            if (paragraph.size() == 1) breaker.addPlain(paragraph.get(0));
            else                       breaker.addMixed(paragraph);
        }
        return breaker.lines;
    }

    /** Splits the spans at line breaks. Each paragraph has at least one span. */
    private static List<List<TextSpan>> paragraphs(List<TextSpan> spans) {
        var paragraphs = new ArrayList<List<TextSpan>>();
        var current    = new ArrayList<TextSpan>();
        for (var span : spans) {
            var parts = span.text().split("\r\n|\r|\n", -1);
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    paragraphs.add(current);
                    current = new ArrayList<>();
                }
                if (!parts[i].isEmpty() || (i < parts.length - 1 && current.isEmpty())) {
                    current.add(new TextSpan(parts[i], span.style()));
                }
            }
        }
        if (current.isEmpty()) current.add(new TextSpan("", spans.get(spans.size() - 1).style()));
        paragraphs.add(current);
        return paragraphs;
    }

    private void addPlain(TextSpan span) {
        var texts = metrics.wrapLines(span.text(), span.style(), maxWidth);
        for (int i = 0; i < texts.size(); i++) {
            lines.add(new Line(List.of(new TextSpan(texts.get(i), span.style())),
                               i == texts.size() - 1));
        }
    }

    private void addMixed(List<TextSpan> paragraph) {
        for (var span : paragraph) {
            String text  = span.text();
            int    start = 0;
            while (start < text.length()) {
                boolean space = text.charAt(start) == ' ';
                int end = start;
                while (end < text.length() && (text.charAt(end) == ' ') == space) end++;
                if (space && !word.isEmpty()) placeWord();
                append(space ? spaces : word, text.substring(start, end), span);
                start = end;
            }
        }
        if (!word.isEmpty()) placeWord();
        spaces.clear();
        if (line.isEmpty()) append(line, "", paragraph.get(0));
        endLine(true);
    }

    private void placeWord() {
        if (!line.isEmpty() && width(line) + width(spaces) + width(word) > maxWidth) {
            endLine(false);
            spaces.clear();
        }
        for (var span : spaces) append(line, span.text(), span);
        spaces.clear();

        if (width(line) + width(word) <= maxWidth) {
            for (var span : word) append(line, span.text(), span);
        } else {
            placeInPieces();
        }
        word = new ArrayList<>();
    }

    /** Cuts a word that is wider than a whole line. */
    private void placeInPieces() {
        float used = width(line);
        for (var span : word) {
            var piece = new StringBuilder();
            for (int c : span.text().codePoints().toArray()) {
                String character = Character.toString(c);
                float  width     = metrics.stringWidth(character, span.style());
                if (used + width > maxWidth && used > 0f) {
                    if (!piece.isEmpty()) append(line, piece.toString(), span);
                    piece.setLength(0);
                    endLine(false);
                    used = 0f;
                }
                piece.append(character);
                used += width;
            }
            if (!piece.isEmpty()) append(line, piece.toString(), span);
        }
    }

    private void endLine(boolean endsParagraph) {
        if (!line.isEmpty()) lines.add(new Line(List.copyOf(line), endsParagraph));
        line = new ArrayList<>();
    }

    private static void append(List<TextSpan> spans, String text, TextSpan source) {
        int last = spans.size() - 1;
        if (last >= 0 && spans.get(last).style().equals(source.style())) {
            spans.set(last, new TextSpan(spans.get(last).text() + text, source.style()));
        } else {
            spans.add(new TextSpan(text, source.style()));
        }
    }

    private float width(List<TextSpan> spans) {
        float width = 0f;
        for (var span : spans) width += metrics.stringWidth(span.text(), span.style());
        return width;
    }
}
