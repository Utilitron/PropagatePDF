package io.propagatepdf.api.builder;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.element.HeaderFooterElement;
import io.propagatepdf.model.element.PageElement;

import java.util.function.Consumer;

/**
 * Fills a page. Content that doesn't fit continues on more pages, which get the same header and
 * footer. Everything added here goes below what is there already.
 */
public final class PageBuilder {

    private final ColumnBuilder body = new ColumnBuilder();
    private ColumnBuilder header;
    private ColumnBuilder footer;
    private PageSize      pageSize;
    private float         marginPt;

    PageBuilder() {}

    /** Gives this page and its continuation a size other than the document's. */
    public PageBuilder pageSize(PageSize size) {
        this.pageSize = size;
        return this;
    }

    /** Gives this page and its continuation a margin other than the document's. */
    public PageBuilder margin(float pt) {
        if (pt <= 0) throw new IllegalArgumentException("margin must be > 0, got: " + pt);
        this.marginPt = pt;
        return this;
    }

    /** Sets what stands at the top of every page. */
    public PageBuilder header(Consumer<ColumnBuilder> configurator) {
        header = new ColumnBuilder();
        configurator.accept(header);
        return this;
    }

    /** Sets what stands at the bottom of every page. */
    public PageBuilder footer(Consumer<ColumnBuilder> configurator) {
        footer = new ColumnBuilder();
        configurator.accept(footer);
        return this;
    }

    /** Gives access to the page's column, for everything that has no shortcut here. */
    public PageBuilder column(Consumer<ColumnBuilder> configurator) {
        configurator.accept(body);
        return this;
    }

    /** Adds a text. The result is for styling it. */
    public TextBuilder text(String content) {
        return body.text(content);
    }

    /** Adds an image. The result is for setting its size and place. */
    public ImageBuilder image(Image image) {
        return body.image(image);
    }

    /** Adds an area to draw in, for example a chart. The size is in points. */
    public PageBuilder canvas(float width, float height, Consumer<CanvasBuilder> configurator) {
        body.canvas(width, height, configurator);
        return this;
    }

    public PageBuilder spacer(float pt) {
        body.spacer(pt);
        return this;
    }

    /** Continues on a new page. */
    public PageBuilder pageBreak() {
        body.pageBreak();
        return this;
    }

    public PageBuilder table(Consumer<TableBuilder> configurator) {
        body.table(configurator);
        return this;
    }

    /** Adds a row of things that stand side by side. */
    public PageBuilder row(Consumer<RowBuilder> configurator) {
        body.row(configurator);
        return this;
    }

    /** Adds a part that moves to the next page as a whole when it doesn't fit on this one. */
    public PageBuilder keepTogether(Consumer<ColumnBuilder> configurator) {
        body.keepTogether(configurator);
        return this;
    }

    PageElement build() {
        return new PageElement(
            header == null ? null : HeaderFooterElement.header(header.build()),
            footer == null ? null : HeaderFooterElement.footer(footer.build()),
            body.build(), pageSize, marginPt);
    }
}
