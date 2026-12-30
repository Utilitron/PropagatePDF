package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.List;

/**
 * Content that {@link PageElement} repeats at the top or bottom of each page.
 */
public record HeaderFooterElement(LayoutElement content, Position position) implements LayoutElement {

    public HeaderFooterElement {
        if (content == null) throw new NullPointerException("content");
    }

    public static HeaderFooterElement header(LayoutElement content) {
        return new HeaderFooterElement(content, Position.HEADER);
    }

    public static HeaderFooterElement footer(LayoutElement content) {
        return new HeaderFooterElement(content, Position.FOOTER);
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return content.measure(constraint, ctx);
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        return content.resolve(constraint, ctx);
    }

    public enum Position { HEADER, FOOTER }
}
