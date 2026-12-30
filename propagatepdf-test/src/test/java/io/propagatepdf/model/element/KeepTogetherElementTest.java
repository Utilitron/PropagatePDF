package io.propagatepdf.model.element;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.engine.layout.FontMetrics;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("KeepTogetherElement")
class KeepTogetherElementTest {

    // A4 content area: 595 - 72 = 523 wide, 842 - 72 = 770 tall
    private static final PageSize A4       = new PageSize(595f, 842f);
    private static final float    MARGIN   = 36f;
    private static final float    CONTENT_H = 842f - (MARGIN * 2);  // 770pt

    private LayoutContext ctx;

    @BeforeEach
    void setUp() {
        ctx = new LayoutContext(A4, MARGIN, FontMetrics.stub());
    }

    @Test
    @DisplayName("child that fits on current page is resolved without a page break")
    void fits_noPageBreak() {
        // Child is 50pt tall; page is empty → should fit
        var child  = new SpacerElement(50f);
        var keeper = KeepTogetherElement.of(child);

        List<ResolvedFragment> fragments = keeper.resolve(
            SizeConstraint.unbounded(400f), ctx);

        boolean hasPageBoundary = fragments.stream()
            .anyMatch(f -> f instanceof ResolvedFragment.PageBoundary);
        assertThat(hasPageBoundary).isFalse();
    }

    @Test
    @DisplayName("child that doesn't fit triggers a page break before it")
    void doesNotFit_injectsPageBreakFirst() {
        // Simulate cursor near the bottom — only 30pt remaining
        ctx.advanceCursor(CONTENT_H - 30f);

        var child  = new SpacerElement(50f);  // 50pt > 30pt remaining
        var keeper = KeepTogetherElement.of(child);

        List<ResolvedFragment> fragments = keeper.resolve(
            ctx.remainingPageSpace(), ctx);

        assertThat(fragments).isNotEmpty();
        assertThat(fragments.get(0))
            .as("first fragment must be PageBoundary when keep-together fires")
            .isInstanceOf(ResolvedFragment.PageBoundary.class);
    }

    @Test
    @DisplayName("child taller than a full page resolves without a break (graceful degradation)")
    void tallerThanPage_resolvesWithoutBreak() {
        // Child is bigger than the whole page — keep-together cannot be honoured
        var child  = new SpacerElement(CONTENT_H + 100f);
        var keeper = KeepTogetherElement.of(child);

        // Should not throw; should log a warning and proceed
        assertThatCode(() -> keeper.resolve(ctx.remainingPageSpace(), ctx))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("measure delegates to child's measure")
    void measure_delegatesToChild() {
        var child  = new SpacerElement(80f);
        var keeper = KeepTogetherElement.of(child);

        float h = keeper.measure(SizeConstraint.unbounded(400f), ctx);
        assertThat(h).isEqualTo(80f);
    }

    @Test
    @DisplayName("null child is rejected")
    void nullChild_isRejected() {
        assertThatNullPointerException()
            .isThrownBy(() -> KeepTogetherElement.of(null));
    }
}
