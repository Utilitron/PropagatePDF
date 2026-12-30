package io.propagatepdf.api.builder;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.Border;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.model.element.LayoutElement;
import io.propagatepdf.model.element.TableCell;
import io.propagatepdf.model.element.TableColumn;
import io.propagatepdf.model.element.TableElement;
import io.propagatepdf.model.element.TableRow;
import io.propagatepdf.model.element.TextElement;
import io.propagatepdf.model.geometry.Insets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Fills a table. The columns come first. Cells then fill the rows from left to right, and a new
 * row starts by itself when all columns are filled. Header rows repeat on every page.
 *
 * <pre>{@code
 * col.table(table -> {
 *     table.columns(c -> c.relative(3).fixed(60)).cellPadding(4).rowLines(0.5f, Color.GRAY_200);
 *     table.header(h -> {
 *         h.cell().text("Description").bold();
 *         h.cell().text("Price").bold().alignRight();
 *     });
 *     table.body(b -> {
 *         for (var item : items) {
 *             b.cell().text(item.name());
 *             b.cell().text(item.price()).alignRight();
 *         }
 *     });
 * });
 * }</pre>
 */
public final class TableBuilder {

    private final List<TableColumn> columns    = new ArrayList<>();
    private final List<TableRow>    headerRows = new ArrayList<>();
    private final List<TableRow>    bodyRows   = new ArrayList<>();
    private final BoxStyle.Builder  boxBuilder = BoxStyle.builder();
    private Insets cellPadding = Insets.ZERO;
    private Border cellBorder  = Border.NONE;
    private Color  stripeColor = null;

    TableBuilder() {}

    /** Defines the columns. Call this before {@link #header} and {@link #body}. */
    public TableBuilder columns(Consumer<ColumnDefBuilder> configurator) {
        configurator.accept(new ColumnDefBuilder(columns));
        return this;
    }

    /** Adds one or more rows that repeat on every page. */
    public TableBuilder header(Consumer<RowCellBuilder> configurator) {
        headerRows.addAll(rows(configurator, true));
        return this;
    }

    public TableBuilder body(Consumer<RowCellBuilder> configurator) {
        bodyRows.addAll(rows(configurator, false));
        return this;
    }

    private List<TableRow> rows(Consumer<RowCellBuilder> configurator, boolean header) {
        if (columns.isEmpty()) {
            throw new IllegalStateException("TableBuilder: no columns defined. Call columns() first.");
        }
        var cells = new RowCellBuilder();
        configurator.accept(cells);
        return cells.buildRows(columns.size(), header);
    }

    /** Sets the padding of all cells that don't set their own. */
    public TableBuilder cellPadding(float all) {
        cellPadding = Insets.of(all);
        return this;
    }

    public TableBuilder cellPadding(float vertical, float horizontal) {
        cellPadding = Insets.of(vertical, horizontal);
        return this;
    }

    /** Draws lines around all cells that don't have a border of their own. */
    public TableBuilder grid(float widthPt, Color color) {
        cellBorder = Border.all(widthPt, color);
        return this;
    }

    /** Draws a line below each row, except in cells with a border of their own. */
    public TableBuilder rowLines(float widthPt, Color color) {
        cellBorder = Border.only(Border.Side.BOTTOM, widthPt, color);
        return this;
    }

    /** Colors every second body row, except cells with a background of their own. */
    public TableBuilder stripes(Color color) {
        stripeColor = color;
        return this;
    }

    public TableBuilder background(Color c) {
        boxBuilder.background(c);
        return this;
    }

    public TableBuilder border(float widthPt, Color color) {
        boxBuilder.border(Border.all(widthPt, color));
        return this;
    }

    public TableBuilder margin(float all) {
        boxBuilder.margin(all);
        return this;
    }

    TableElement build() {
        if (headerRows.isEmpty() && bodyRows.isEmpty()) {
            throw new IllegalStateException("TableBuilder: the table has no rows.");
        }
        return new TableElement(columns, withDefaults(headerRows, null),
            withDefaults(bodyRows, stripeColor), boxBuilder.build());
    }

    private List<TableRow> withDefaults(List<TableRow> rows, Color stripe) {
        var result = new ArrayList<TableRow>();
        for (int i = 0; i < rows.size(); i++) {
            var row        = rows.get(i);
            var background = i % 2 == 1 ? stripe : null;
            result.add(new TableRow(
                row.cells().stream().map(cell -> withDefaults(cell, background)).toList(), row.isHeader()));
        }
        return result;
    }

    private TableCell withDefaults(TableCell cell, Color background) {
        var style   = cell.boxStyle();
        var builder = style.toBuilder();
        if (style.padding().equals(Insets.ZERO)) builder.padding(cellPadding);
        if (!style.border().hasAny())            builder.border(cellBorder);
        if (style.background() == null)          builder.background(background);
        return new TableCell(cell.content(), cell.colspan(), builder.build());
    }

    /** Defines the columns of a table, from left to right. */
    public static final class ColumnDefBuilder {
        private final List<TableColumn> columns;

        private ColumnDefBuilder(List<TableColumn> columns) {
            this.columns = columns;
        }

        /** Adds a column that gets this share of the width that fixed columns leave. */
        public ColumnDefBuilder relative(float ratio) {
            columns.add(TableColumn.relative(ratio));
            return this;
        }

        /** Adds a column with ratio 1. */
        public ColumnDefBuilder equal() {
            return relative(1f);
        }

        /** Adds a column with this width in points. */
        public ColumnDefBuilder fixed(float widthPt) {
            columns.add(TableColumn.fixed(widthPt));
            return this;
        }
    }

    /** Adds cells to the rows of a table. */
    public static final class RowCellBuilder {
        private final List<CellBuilder> cells = new ArrayList<>();

        private RowCellBuilder() {}

        /** Adds a cell. The result is for filling it. */
        public CellBuilder cell() {
            return cell(1);
        }

        /** Adds a cell that covers several columns. */
        public CellBuilder cell(int colspan) {
            var cell = new CellBuilder(colspan);
            cells.add(cell);
            return cell;
        }

        private List<TableRow> buildRows(int columnCount, boolean header) {
            var rows   = new ArrayList<TableRow>();
            var row    = new ArrayList<TableCell>();
            int filled = 0;
            for (var cell : cells) {
                row.add(cell.build());
                filled += cell.colspan;
                if (filled >= columnCount) {
                    rows.add(new TableRow(row, header));
                    row.clear();
                    filled = 0;
                }
            }
            if (!row.isEmpty()) rows.add(new TableRow(row, header));
            return rows;
        }
    }

    /** Fills and styles a cell. Set the style first, because {@code text} returns the text. */
    public static final class CellBuilder {
        private final int              colspan;
        private final BoxStyle.Builder boxBuilder = BoxStyle.builder();
        private Supplier<? extends LayoutElement> content = () -> TextElement.of("");

        private CellBuilder(int colspan) {
            this.colspan = colspan;
        }

        public TextBuilder text(String text) {
            var builder = new TextBuilder(text);
            content = builder::build;
            return builder;
        }

        public TextBuilder text(Number value) {
            return text(value.toString());
        }

        public ImageBuilder image(Image image) {
            var builder = new ImageBuilder(image);
            content = builder::build;
            return builder;
        }

        /** Fills the cell with several things below one another. */
        public void column(Consumer<ColumnBuilder> configurator) {
            var builder = new ColumnBuilder();
            configurator.accept(builder);
            content = builder::build;
        }

        public CellBuilder padding(float all) {
            boxBuilder.padding(all);
            return this;
        }

        public CellBuilder background(Color c) {
            boxBuilder.background(c);
            return this;
        }

        public CellBuilder background(String hex) {
            return background(Color.fromHex(hex));
        }

        public CellBuilder border(Border border) {
            boxBuilder.border(border);
            return this;
        }

        public CellBuilder borderBottom(float widthPt, Color color) {
            boxBuilder.border(Border.Side.BOTTOM, widthPt, color);
            return this;
        }

        private TableCell build() {
            return new TableCell(content.get(), colspan, boxBuilder.build());
        }
    }
}
