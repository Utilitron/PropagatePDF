package io.propagatepdf.model.element;

import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.engine.layout.FontMetrics;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PageBreakElement")
class PageBreakElementTest {

    private LayoutContext ctx;

    @BeforeEach
    void setUp() {
        ctx = new LayoutContext(PageSizes.A4, 36f, FontMetrics.stub());
    }

    @Test
    @DisplayName("measure always returns 0")
    void measure_returnsZero() {
        var pb = new PageBreakElement();
        assertThat(pb.measure(SizeConstraint.unbounded(400f), ctx)).isZero();
    }

    @Test
    @DisplayName("resolve emits exactly one PageBoundary fragment")
    void resolve_emitsOnePageBoundary() {
        var pb = new PageBreakElement();
        List<ResolvedFragment> frags = pb.resolve(SizeConstraint.unbounded(400f), ctx);

        assertThat(frags).hasSize(1);
        assertThat(frags.get(0)).isInstanceOf(ResolvedFragment.PageBoundary.class);
    }

    @Test
    @DisplayName("resolve increments the page counter")
    void resolve_incrementsPageCounter() {
        int before = ctx.currentPage();
        new PageBreakElement().resolve(SizeConstraint.unbounded(400f), ctx);
        assertThat(ctx.currentPage()).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("resolve resets the cursor to zero")
    void resolve_resetsCursor() {
        ctx.advanceCursor(300f);
        new PageBreakElement().resolve(SizeConstraint.unbounded(400f), ctx);
        assertThat(ctx.cursorY()).isZero();
    }

    @Test
    @DisplayName("PageBoundary carries the default page size when no override given")
    void pageBreak_inheritsDocumentPageSize() {
        var pb = new PageBreakElement();
        var frags = pb.resolve(SizeConstraint.unbounded(400f), ctx);

        var boundary = (ResolvedFragment.PageBoundary) frags.get(0);
        assertThat(boundary.pageSize()).isEqualTo(PageSizes.A4);
    }
}
