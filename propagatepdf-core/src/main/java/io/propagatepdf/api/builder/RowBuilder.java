package io.propagatepdf.api.builder;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.Border;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.model.element.LayoutElement;
import io.propagatepdf.model.element.RowElement;
import io.propagatepdf.model.element.RowItem;
import io.propagatepdf.model.element.SpacerElement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Places items side by side. Their ratios divide the width.
 *
 * <pre>{@code
 * col.row(row -> {
 *     row.gutter(12);
 *     row.item(2).text("Two thirds");
 *     row.item(1).column(c -> {
 *         c.text("One third,");
 *         c.text("two lines");
 *     });
 * });
 * }</pre>
 */
public final class RowBuilder {

    private final List<SlotBuilder> slots      = new ArrayList<>();
    private final BoxStyle.Builder  boxBuilder = BoxStyle.builder();
    private float                   gutterPt   = 0f;

    RowBuilder() {}

    /** Sets the gap between the items, in points. */
    public RowBuilder gutter(float pt) {
        this.gutterPt = pt;
        return this;
    }

    public RowBuilder background(Color c)    { boxBuilder.background(c); return this; }
    public RowBuilder background(String hex) { return background(Color.fromHex(hex)); }
    public RowBuilder padding(float all)     { boxBuilder.padding(all);  return this; }

    public RowBuilder border(float widthPt, Color color) {
        boxBuilder.border(Border.all(widthPt, color));
        return this;
    }

    /** Adds an item with ratio 1. */
    public SlotBuilder item() {
        return item(1f);
    }

    /** Adds an item. The result is for filling it. */
    public SlotBuilder item(float ratio) {
        var slot = new SlotBuilder(ratio);
        slots.add(slot);
        return slot;
    }

    RowElement build() {
        if (slots.isEmpty()) {
            throw new IllegalStateException("RowBuilder: no items defined.");
        }
        return new RowElement(
            slots.stream().map(slot -> new RowItem(slot.content.get(), slot.ratio)).toList(),
            gutterPt, boxBuilder.build());
    }

    /** Fills an item of a row. An item that isn't filled leaves its room empty. */
    public static final class SlotBuilder {
        private final float ratio;
        private Supplier<? extends LayoutElement> content = () -> SpacerElement.of(0f);

        private SlotBuilder(float ratio) {
            this.ratio = ratio;
        }

        public TextBuilder text(String text) {
            var builder = new TextBuilder(text);
            content = builder::build;
            return builder;
        }

        public ImageBuilder image(Image image) {
            var builder = new ImageBuilder(image);
            content = builder::build;
            return builder;
        }

        public void column(Consumer<ColumnBuilder> configurator) {
            var builder = new ColumnBuilder();
            configurator.accept(builder);
            content = builder::build;
        }

        public void empty() {
            content = () -> SpacerElement.of(0f);
        }
    }
}
