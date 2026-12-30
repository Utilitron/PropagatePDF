package io.propagatepdf.engine.layout;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

/**
 * Where layout has got to: the current page, its geometry, and the position of the next element.
 * One context serves one document and is not thread-safe.
 */
public final class LayoutContext {

    /** Allowed rounding error, so that content that fills a page exactly still fits. */
    private static final float TOLERANCE = 0.01f;

    private final FontMetrics  fontMetrics;
    private final Deque<Float> xOffsetStack = new ArrayDeque<>();

    private PageSize pageSize;
    private float    marginPt;
    private float    headerHeight;
    private float    footerHeight;
    private float    cursorY;
    private float    xOffset;
    private int      currentPage = 1;
    private boolean  endless;

    public LayoutContext(PageSize pageSize, float marginPt, FontMetrics fontMetrics) {
        this.fontMetrics = fontMetrics;
        usePage(pageSize, marginPt);
    }

    /** Sets the size and margin of the current page and of those that follow it. */
    public void usePage(PageSize pageSize, float marginPt) {
        this.pageSize = pageSize;
        this.marginPt = marginPt;
        if (contentWidth() <= 0 || contentHeight() <= 0) {
            throw new LayoutException(
                "A margin of " + marginPt + " pt leaves no room on a page of " + pageSize);
        }
    }

    public PageSize    pageSize()    { return pageSize; }
    public float       marginPt()    { return marginPt; }
    public FontMetrics fontMetrics() { return fontMetrics; }

    /** Page width without the margins. */
    public float contentWidth()  { return pageSize.widthPt()  - marginPt * 2; }

    /** Page height without the margins. */
    public float contentHeight() { return pageSize.heightPt() - marginPt * 2; }

    /** Keeps body content on every page between a header and a footer of these heights. */
    public void setBodyBand(float headerHeight, float footerHeight) {
        if (headerHeight + footerHeight >= contentHeight()) {
            throw new LayoutException("The header and footer leave no room for the page content");
        }
        this.headerHeight = headerHeight;
        this.footerHeight = footerHeight;
        this.cursorY      = headerHeight;
    }

    /** Height available to body content on a full page. */
    public float bodyHeight()  { return contentHeight() - footerHeight - headerHeight; }

    /** Top of the body area, measured from the top edge of the page. */
    public float bodyTopY()    { return marginPt + headerHeight; }

    /** Bottom of the body area, measured from the top edge of the page. */
    public float bodyBottomY() { return marginPt + contentHeight() - footerHeight; }

    /** True when nothing has been placed on the current page yet. */
    public boolean atPageTop() { return cursorY <= headerHeight; }

    /** Distance of the next element from the top margin. */
    public float cursorY()     { return cursorY; }

    /** Distance of the next element from the top edge of the page. */
    public float pageY()       { return marginPt + cursorY; }

    public void advanceCursor(float pt) { cursorY += pt; }
    public void setCursorY(float y)     { cursorY = y; }

    public float remainingHeight() {
        return endless ? Float.MAX_VALUE : Math.max(contentHeight() - footerHeight - cursorY, 0f);
    }

    /** True when content of this height fits on the rest of the current page. */
    public boolean fits(float height) {
        return height <= remainingHeight() + TOLERANCE;
    }

    /** The space left on the current page, for the full width of the page. */
    public SizeConstraint remainingPageSpace() {
        return new SizeConstraint(contentWidth(), Math.max(remainingHeight(), 1f));
    }

    /** True while content is laid out that must not break to a new page by itself. */
    public boolean isEndless() { return endless; }

    /** Runs a layout step as if the current page had no end, so it adds no page breaks. */
    public <T> T withoutPageBreaks(Supplier<T> layout) {
        boolean before = endless;
        endless = true;
        try {
            return layout.get();
        } finally {
            endless = before;
        }
    }

    /** Distance of the next element from the left edge of the page. */
    public float cursorX() { return marginPt + xOffset; }

    /** Moves everything placed until the matching {@link #popHorizontalOffset()} to the right. */
    public void pushHorizontalOffset(float offset) {
        xOffsetStack.push(xOffset);
        xOffset += offset;
    }

    public void popHorizontalOffset() {
        xOffset = xOffsetStack.pop();
    }

    /** Number of the current page, starting at 1. */
    public int currentPage() { return currentPage; }

    public void nextPage() {
        currentPage++;
        cursorY = headerHeight;
    }
}
