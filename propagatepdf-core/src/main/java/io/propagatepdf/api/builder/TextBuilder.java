package io.propagatepdf.api.builder;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.style.TextStyle.Alignment;
import io.propagatepdf.model.element.TextElement;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.Insets;

import java.util.ArrayList;
import java.util.List;

/**
 * Styles a text.
 *
 * <pre>{@code
 * col.text("Total: ").fontSize(14).span("$1,234.56").bold().span(" (incl. tax)");
 * }</pre>
 *
 * <p>Methods for the font and color apply to the span added last. Alignment, padding, margin and
 * background apply to the whole text. {@code {pageNumber}} and {@code {totalPages}} in a text are
 * replaced by the numbers.
 */
public final class TextBuilder {

    private static final class SpanState {
        final String      text;
        TextStyle.Builder style;

        SpanState(String text, TextStyle.Builder style) {
            this.text  = text == null ? "" : text;
            this.style = style;
        }
    }

    private final List<SpanState>  spans      = new ArrayList<>();
    private final BoxStyle.Builder boxBuilder = BoxStyle.builder();
    private Alignment alignment = Alignment.LEFT;
    private SpanState current;

    TextBuilder(String text) {
        add(text, TextStyle.BODY.toBuilder());
    }

    private void add(String text, TextStyle.Builder style) {
        current = new SpanState(text, style);
        spans.add(current);
    }

    public TextBuilder fontSize(float pt)           { current.style.fontSize(pt);           return this; }
    public TextBuilder bold()                       { current.style.weight(TextStyle.FontWeight.BOLD);  return this; }
    public TextBuilder italic()                     { current.style.slant(TextStyle.FontSlant.ITALIC); return this; }
    public TextBuilder color(Color c)               { current.style.color(c);               return this; }
    public TextBuilder color(String hex)            { return color(Color.fromHex(hex)); }
    public TextBuilder fontFamily(String family)    { current.style.fontFamily(family);     return this; }
    public TextBuilder lineHeight(float multiplier) { current.style.lineHeight(multiplier); return this; }
    public TextBuilder letterSpacing(float pt)      { current.style.letterSpacing(pt);      return this; }

    public TextBuilder alignLeft()    { alignment = Alignment.LEFT;    return this; }
    public TextBuilder alignRight()   { alignment = Alignment.RIGHT;   return this; }
    public TextBuilder alignCenter()  { alignment = Alignment.CENTER;  return this; }
    public TextBuilder alignJustify() { alignment = Alignment.JUSTIFY; return this; }

    /** Replaces all style settings of the current span, and the alignment of the text. */
    public TextBuilder style(TextStyle style) {
        current.style = style.toBuilder();
        alignment     = style.alignment();
        return this;
    }

    /**
     * Continues the text on the same line with a new style. It starts with the font family, size,
     * color and line height of the text's first span.
     */
    public TextBuilder span(String text) {
        add(text, spans.get(0).style.build().toBuilder()
            .weight(TextStyle.FontWeight.REGULAR)
            .slant(TextStyle.FontSlant.NORMAL)
            .letterSpacing(0f));
        return this;
    }

    /** Continues the text on the same line in the given style. */
    public TextBuilder span(String text, TextStyle style) {
        add(text, style.toBuilder());
        return this;
    }

    public TextBuilder padding(float all) {
        boxBuilder.padding(all);
        return this;
    }

    public TextBuilder marginBottom(float pt) {
        boxBuilder.margin(Insets.of(0f, 0f, pt, 0f));
        return this;
    }

    public TextBuilder background(Color c) {
        boxBuilder.background(c);
        return this;
    }

    public TextBuilder background(String hex) {
        return background(Color.fromHex(hex));
    }

    TextElement build() {
        var built = new ArrayList<TextSpan>();
        for (var span : spans) {
            if (!span.text.isEmpty()) built.add(build(span));
        }
        if (built.isEmpty()) built.add(build(spans.get(0)));
        return new TextElement(built, boxBuilder.build());
    }

    private TextSpan build(SpanState span) {
        return new TextSpan(span.text, span.style.alignment(alignment).build());
    }
}
