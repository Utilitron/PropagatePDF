package io.propagatepdf.model.element;

import io.propagatepdf.api.style.TextStyle;

/**
 * A piece of text in one style. {@code {pageNumber}} and {@code {totalPages}} in it are replaced
 * by the numbers.
 */
public record TextSpan(String text, TextStyle style) {

    public TextSpan {
        if (text  == null) throw new NullPointerException("TextSpan.text");
        if (style == null) throw new NullPointerException("TextSpan.style");
    }

    public static TextSpan of(String text) {
        return new TextSpan(text, TextStyle.BODY);
    }
}
