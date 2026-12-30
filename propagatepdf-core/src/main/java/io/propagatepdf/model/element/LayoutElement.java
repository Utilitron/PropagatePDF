package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.List;

/**
 * Something that takes up room on a page.
 */
public sealed interface LayoutElement
    permits DocumentElement,
            PageElement,
            HeaderFooterElement,
            ColumnElement,
            RowElement,
            TextElement,
            TableElement,
            ImageElement,
            CanvasElement,
            SpacerElement,
            PageBreakElement,
            KeepTogetherElement {

    /**
     * Returns the height in points that this element needs at the given width. The height of the
     * constraint is ignored, and the context must not be changed.
     */
    float measure(SizeConstraint constraint, LayoutContext ctx);

    /**
     * Places this element at the context's position and moves that position below it. Where the
     * element runs over the end of a page, the result has a {@link ResolvedFragment.PageBoundary}.
     */
    List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx);
}
