package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.List;

/**
 * An empty gap. At the bottom of a page it shrinks to the room that is left.
 */
public record SpacerElement(float heightPt) implements LayoutElement {

    public SpacerElement {
        if (heightPt < 0) throw new IllegalArgumentException("SpacerElement.heightPt must be >= 0");
    }

    public static SpacerElement of(float heightPt) { return new SpacerElement(heightPt); }

    public static SpacerElement xs()  { return new SpacerElement(4f);  }
    public static SpacerElement sm()  { return new SpacerElement(8f);  }
    public static SpacerElement md()  { return new SpacerElement(16f); }
    public static SpacerElement lg()  { return new SpacerElement(24f); }
    public static SpacerElement xl()  { return new SpacerElement(40f); }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return heightPt;
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        ctx.advanceCursor(Math.min(heightPt, constraint.heightPt()));
        return List.of();
    }
}
