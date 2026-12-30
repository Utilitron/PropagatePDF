package io.propagatepdf.model.element;

/**
 * The width of a table column: either a number of points, or a share of the width that the fixed
 * columns leave.
 */
public record TableColumn(float size, boolean isFixed) {

    public TableColumn {
        if (size <= 0f) throw new IllegalArgumentException("The size of a column must be > 0");
    }

    public static TableColumn relative(float weight) {
        return new TableColumn(weight, false);
    }

    public static TableColumn fixed(float widthPt) {
        return new TableColumn(widthPt, true);
    }
}
