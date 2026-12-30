package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * Starts a new page. It has no effect inside rows, table cells, headers and footers, where
 * content stands side by side or belongs to one page.
 */
public record PageBreakElement() implements LayoutElement {

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return 0f;
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        if (ctx.isEndless()) return List.of();
        var result = new ArrayList<ResolvedFragment>();
        PageSplitter.newPage(result, ctx);
        return result;
    }
}
