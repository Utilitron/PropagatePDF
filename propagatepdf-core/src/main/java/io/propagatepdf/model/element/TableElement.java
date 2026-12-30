package io.propagatepdf.model.element;

import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A table. It breaks to a new page between rows and repeats its header rows there. Only a row
 * that is taller than a page is split.
 *
 * @param columns     must not be empty
 * @param headerRows  rows that repeat on every page; may be empty
 */
public record TableElement(
    List<TableColumn> columns,
    List<TableRow>    headerRows,
    List<TableRow>    bodyRows,
    BoxStyle          boxStyle
) implements LayoutElement {

    public TableElement {
        if (columns == null || columns.isEmpty())
            throw new IllegalArgumentException("TableElement must have at least one column");
        columns    = List.copyOf(columns);
        headerRows = headerRows == null ? List.of() : List.copyOf(headerRows);
        bodyRows   = bodyRows   == null ? List.of() : List.copyOf(bodyRows);
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        var widths = columnWidths(boxStyle.innerWidth(constraint.widthPt()));
        return boxStyle.verticalOverhead()
             + heightOf(headerRows, widths, ctx) + heightOf(bodyRows, widths, ctx);
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        var   widths       = columnWidths(boxStyle.innerWidth(constraint.widthPt()));
        float headerHeight = heightOf(headerRows, widths, ctx);
        var   content      = new ArrayList<ResolvedFragment>();

        // A header that fills most of the page would leave no room for rows, so it isn't repeated
        var   repeated   = headerHeight <= ctx.bodyHeight() / 2 ? headerRows : List.<TableRow>of();
        float pageHeight = ctx.bodyHeight() - (repeated.isEmpty() ? 0f : headerHeight);

        boolean freshPage = ctx.atPageTop();
        ctx.advanceCursor(boxStyle.margin().top());
        float top = ctx.pageY();
        ctx.advanceCursor(boxStyle.padding().top());
        ctx.pushHorizontalOffset(boxStyle.margin().left() + boxStyle.padding().left());

        // Keep the header with the first row
        float firstHeight = bodyRows.isEmpty() ? 0f : bodyRows.get(0).measure(widths, ctx);
        if (!freshPage && !ctx.fits(headerHeight + Math.min(firstHeight, pageHeight))) {
            PageSplitter.newPage(content, ctx);
        }
        if (repeated.isEmpty()) headerRows.forEach(row -> placeRow(row, widths, pageHeight, List.of(), ctx, content));
        else                    addRows(repeated, widths, ctx, content);

        for (var row : bodyRows) placeRow(row, widths, pageHeight, repeated, ctx, content);

        ctx.popHorizontalOffset();
        ctx.advanceCursor(boxStyle.padding().bottom());
        var result = BoxPainter.paint(boxStyle, ctx.cursorX() + boxStyle.margin().left(), top,
            constraint.widthPt() - boxStyle.margin().horizontal(), linesLast(content), ctx);
        ctx.advanceCursor(boxStyle.margin().bottom());
        return result;
    }

    /** Draws lines after the rest of their page, so that a row's background can't cover the line above it. */
    private static List<ResolvedFragment> linesLast(List<ResolvedFragment> content) {
        var result = new ArrayList<ResolvedFragment>(content.size());
        var lines  = new ArrayList<ResolvedFragment>();
        for (var fragment : content) {
            if (fragment instanceof ResolvedFragment.DrawLine) {
                lines.add(fragment);
                continue;
            }
            if (fragment instanceof ResolvedFragment.PageBoundary) {
                result.addAll(lines);
                lines.clear();
            }
            result.add(fragment);
        }
        result.addAll(lines);
        return result;
    }

    /** Places a row, on a new page if needed. */
    private static void placeRow(TableRow row, float[] widths, float pageHeight, List<TableRow> repeated,
                                 LayoutContext ctx, List<ResolvedFragment> result) {
        float height = row.measure(widths, ctx);
        if (!ctx.fits(height) && height > pageHeight) {
            float start     = ctx.cursorY();
            var   fragments = row.resolve(widths, height, ctx);
            ctx.setCursorY(start);
            PageSplitter.place(fragments, height, ctx, result, page -> addRows(repeated, widths, ctx, page));
            return;
        }
        if (!ctx.fits(height)) {
            PageSplitter.newPage(result, ctx);
            addRows(repeated, widths, ctx, result);
        }
        result.addAll(row.resolve(widths, height, ctx));
    }

    private static void addRows(List<TableRow> rows, float[] widths, LayoutContext ctx,
                                List<ResolvedFragment> result) {
        for (var row : rows) result.addAll(row.resolve(widths, row.measure(widths, ctx), ctx));
    }

    private static float heightOf(List<TableRow> rows, float[] widths, LayoutContext ctx) {
        float height = 0f;
        for (var row : rows) height += row.measure(widths, ctx);
        return height;
    }

    private float[] columnWidths(float totalWidth) {
        float fixed   = 0f;
        float weights = 0f;
        for (var column : columns) {
            if (column.isFixed()) fixed   += column.size();
            else                  weights += column.size();
        }
        // Fixed columns shrink when they don't fit, and leave the others at least a fifth
        float room       = weights > 0 ? totalWidth * 0.8f : totalWidth;
        float fixedScale = fixed > room ? room / fixed : 1f;
        float perWeight  = weights > 0 ? (totalWidth - fixed * fixedScale) / weights : 0f;

        var widths = new float[columns.size()];
        for (int i = 0; i < widths.length; i++) {
            var column = columns.get(i);
            widths[i] = column.size() * (column.isFixed() ? fixedScale : perWeight);
        }
        return widths;
    }
}
