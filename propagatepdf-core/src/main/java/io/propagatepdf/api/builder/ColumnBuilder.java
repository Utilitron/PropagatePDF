package io.propagatepdf.api.builder;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.Border;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.model.element.*;
import io.propagatepdf.model.geometry.Insets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Fills a column: whatever is added goes below what is there already.
 *
 * <pre>{@code
 * page.column(col -> {
 *     col.spacing(8);
 *     col.text("Heading").fontSize(18).bold();
 *     col.text("A paragraph.");
 *     col.row(row -> {
 *         row.item(1).text("Left");
 *         row.item(2).text("Right");
 *     });
 * });
 * }</pre>
 */
public final class ColumnBuilder {

    /** Built last, because a text can still be styled after it was added. */
    private final List<Supplier<? extends LayoutElement>> children = new ArrayList<>();
    private final BoxStyle.Builder boxBuilder = BoxStyle.builder();
    private float spacingPt = 0f;

    ColumnBuilder() {}

    /** Sets the gap between the parts of this column, in points. */
    public ColumnBuilder spacing(float pt) {
        this.spacingPt = pt;
        return this;
    }

    public ColumnBuilder padding(float all) {
        boxBuilder.padding(all);
        return this;
    }

    public ColumnBuilder padding(Insets insets) {
        boxBuilder.padding(insets);
        return this;
    }

    public ColumnBuilder margin(float all) {
        boxBuilder.margin(all);
        return this;
    }

    public ColumnBuilder margin(Insets insets) {
        boxBuilder.margin(insets);
        return this;
    }

    public ColumnBuilder background(Color c) {
        boxBuilder.background(c);
        return this;
    }

    public ColumnBuilder background(String hex) {
        return background(Color.fromHex(hex));
    }

    public ColumnBuilder border(Border border) {
        boxBuilder.border(border);
        return this;
    }

    public ColumnBuilder border(float widthPt, Color color) {
        return border(Border.all(widthPt, color));
    }

    public ColumnBuilder borderBottom(float widthPt, Color color) {
        boxBuilder.border(Border.Side.BOTTOM, widthPt, color);
        return this;
    }

    public ColumnBuilder borderTop(float widthPt, Color color) {
        boxBuilder.border(Border.Side.TOP, widthPt, color);
        return this;
    }

    public ColumnBuilder cornerRadius(float r) {
        boxBuilder.cornerRadius(r);
        return this;
    }

    /** Adds a text. The result is for styling it. */
    public TextBuilder text(String content) {
        var text = new TextBuilder(content);
        children.add(text::build);
        return text;
    }

    /** Adds a text that is put together with {@link TextBuilder#span(String)}. */
    public TextBuilder text() {
        return text("");
    }

    /** Adds an image. The result is for setting its size and place. */
    public ImageBuilder image(Image image) {
        var builder = new ImageBuilder(image);
        children.add(builder::build);
        return builder;
    }

    /** Adds an area to draw in, for example a chart. The size is in points. */
    public ColumnBuilder canvas(float width, float height, Consumer<CanvasBuilder> configurator) {
        var canvas = new CanvasBuilder(width, height);
        configurator.accept(canvas);
        return add(canvas.build());
    }

    /** Adds a horizontal line. */
    public ColumnBuilder rule(float widthPt, Color color) {
        var style = BoxStyle.builder().border(Border.Side.TOP, widthPt, color)
            .padding(Insets.of(widthPt, 0f, 0f, 0f)).build();
        return add(new ColumnElement(List.of(SpacerElement.of(0f)), 0f, style));
    }

    /** Adds an empty gap. */
    public ColumnBuilder spacer(float pt) {
        return add(new SpacerElement(pt));
    }

    /** Continues on a new page. */
    public ColumnBuilder pageBreak() {
        return add(new PageBreakElement());
    }

    /** Adds a column inside this one, with its own padding, background and border. */
    public ColumnBuilder column(Consumer<ColumnBuilder> configurator) {
        var nested = new ColumnBuilder();
        configurator.accept(nested);
        children.add(nested::build);
        return this;
    }

    /** Adds a row of things that stand side by side. */
    public ColumnBuilder row(Consumer<RowBuilder> configurator) {
        var row = new RowBuilder();
        configurator.accept(row);
        children.add(row::build);
        return this;
    }

    public ColumnBuilder table(Consumer<TableBuilder> configurator) {
        var table = new TableBuilder();
        configurator.accept(table);
        children.add(table::build);
        return this;
    }

    /** Adds a part that moves to the next page as a whole when it doesn't fit on this one. */
    public ColumnBuilder keepTogether(Consumer<ColumnBuilder> configurator) {
        var inner = new ColumnBuilder();
        configurator.accept(inner);
        children.add(() -> KeepTogetherElement.of(inner.build()));
        return this;
    }

    public ColumnBuilder add(LayoutElement element) {
        children.add(() -> element);
        return this;
    }

    ColumnElement build() {
        var built = new ArrayList<LayoutElement>();
        for (var child : children) built.add(child.get());
        if (built.isEmpty()) built.add(SpacerElement.of(0f));
        return new ColumnElement(built, spacingPt, boxBuilder.build());
    }
}
