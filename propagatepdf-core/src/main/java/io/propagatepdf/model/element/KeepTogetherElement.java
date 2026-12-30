package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * Moves its child to a new page when it doesn't fit on the rest of the current one. A child
 * taller than a page starts on a new page and breaks where it has to.
 */
public record KeepTogetherElement(LayoutElement child) implements LayoutElement {

    public KeepTogetherElement {
        if (child == null) throw new NullPointerException("KeepTogetherElement.child");
    }

    public static KeepTogetherElement of(LayoutElement child) {
        return new KeepTogetherElement(child);
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return child.measure(constraint, ctx);
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        var result = new ArrayList<ResolvedFragment>();
        if (!ctx.atPageTop() && !ctx.fits(child.measure(constraint, ctx))) {
            PageSplitter.newPage(result, ctx);
        }
        result.addAll(child.resolve(constraint, ctx));
        return result;
    }
}
