package io.propagatepdf.model.element;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.engine.layout.FontMetrics;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.SizeConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("SpacerElement")
class SpacerElementTest {

    private LayoutContext ctx;

    @BeforeEach
    void setUp() {
        ctx = new LayoutContext(new PageSize(595f, 842f), 36f, FontMetrics.stub());
    }

    @Test
    @DisplayName("measure returns the declared height")
    void measure_returnsHeight() {
        var spacer = new SpacerElement(24f);
        float h = spacer.measure(SizeConstraint.unbounded(400f), ctx);
        assertThat(h).isEqualTo(24f);
    }

    @Test
    @DisplayName("resolve produces no drawing fragments")
    void resolve_producesNoFragments() {
        var spacer = new SpacerElement(16f);
        var fragments = spacer.resolve(SizeConstraint.unbounded(400f), ctx);
        assertThat(fragments).isEmpty();
    }

    @Test
    @DisplayName("resolve advances cursor by declared height")
    void resolve_advancesCursor() {
        var spacer = new SpacerElement(20f);
        float before = ctx.cursorY();
        spacer.resolve(SizeConstraint.unbounded(400f), ctx);
        assertThat(ctx.cursorY()).isEqualTo(before + 20f);
    }

    @Test
    @DisplayName("resolve clamps to available height when near page bottom")
    void resolve_clampsToAvailableHeight() {
        // Only 10pt remains on the page — spacer of 20pt should only consume 10pt
        var constraint = new SizeConstraint(400f, 10f);
        var spacer = new SpacerElement(20f);
        float before = ctx.cursorY();
        spacer.resolve(constraint, ctx);
        assertThat(ctx.cursorY()).isLessThanOrEqualTo(before + 10f);
    }

    @Test
    @DisplayName("zero-height spacer is valid")
    void zeroHeight_isValid() {
        var spacer = new SpacerElement(0f);
        assertThat(spacer.measure(SizeConstraint.unbounded(400f), ctx)).isZero();
        assertThat(spacer.resolve(SizeConstraint.unbounded(400f), ctx)).isEmpty();
    }

    @Test
    @DisplayName("negative height is rejected")
    void negativeHeight_isRejected() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new SpacerElement(-1f))
            .withMessageContaining("heightPt must be >= 0");
    }

    @Test
    @DisplayName("named presets produce expected heights")
    void namedPresets_haveCorrectHeights() {
        assertThat(SpacerElement.xs().heightPt()).isEqualTo(4f);
        assertThat(SpacerElement.sm().heightPt()).isEqualTo(8f);
        assertThat(SpacerElement.md().heightPt()).isEqualTo(16f);
        assertThat(SpacerElement.lg().heightPt()).isEqualTo(24f);
        assertThat(SpacerElement.xl().heightPt()).isEqualTo(40f);
    }
}
