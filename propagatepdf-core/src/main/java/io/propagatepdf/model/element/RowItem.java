package io.propagatepdf.model.element;

/**
 * An item of a {@link RowElement}.
 *
 * @param ratio  share of the row's width: an item with ratio 3 is three times as wide as one
 *               with ratio 1
 */
public record RowItem(LayoutElement element, float ratio) {

    public RowItem {
        if (element == null) throw new NullPointerException("RowItem.element");
        if (ratio   <= 0f)   throw new IllegalArgumentException("RowItem.ratio must be > 0");
    }
}
