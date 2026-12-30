package io.propagatepdf.model.element;

import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * A row of a {@link TableElement}, as high as its tallest cell.
 *
 * @param cells     must not be empty; together they should cover all columns of the table
 * @param isHeader  true for rows that repeat on every page
 */
public record TableRow(List<TableCell> cells, boolean isHeader) {

    public TableRow {
        if (cells == null || cells.isEmpty())
            throw new IllegalArgumentException("TableRow must have at least one cell");
        cells = List.copyOf(cells);
    }

    public static TableRow header(List<TableCell> cells) {
        return new TableRow(cells, true);
    }

    public static TableRow body(List<TableCell> cells) {
        return new TableRow(cells, false);
    }

    /** Number of columns the cells cover. */
    public int effectiveColumnCount() {
        return cells.stream().mapToInt(TableCell::colspan).sum();
    }

    float measure(float[] columnWidths, LayoutContext ctx) {
        float height = 0f;
        int   column = 0;
        for (var cell : cells) {
            height  = Math.max(height, cell.measure(widthOf(cell, column, columnWidths), ctx));
            column += cell.colspan();
        }
        return height;
    }

    List<ResolvedFragment> resolve(float[] columnWidths, float height, LayoutContext ctx) {
        var   result = new ArrayList<ResolvedFragment>();
        float top    = ctx.cursorY();
        float x      = 0f;
        int   column = 0;
        for (var cell : cells) {
            float width = widthOf(cell, column, columnWidths);
            ctx.setCursorY(top);
            ctx.pushHorizontalOffset(x);
            result.addAll(ctx.withoutPageBreaks(() -> cell.resolve(width, height, ctx)));
            ctx.popHorizontalOffset();
            x      += width;
            column += cell.colspan();
        }
        ctx.setCursorY(top + height);
        return result;
    }

    private static float widthOf(TableCell cell, int column, float[] columnWidths) {
        float width = 0f;
        for (int i = column; i < Math.min(column + cell.colspan(), columnWidths.length); i++) {
            width += columnWidths[i];
        }
        return width;
    }
}
