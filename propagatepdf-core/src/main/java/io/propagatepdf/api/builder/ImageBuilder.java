package io.propagatepdf.api.builder;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.TextStyle.Alignment;
import io.propagatepdf.model.element.ImageElement;
import io.propagatepdf.model.element.ImageElement.FitMode;

/**
 * Sets the size and place of an image. Without a size it has its own, at 96 pixels to the inch.
 * An image is never larger than the room it has.
 */
public final class ImageBuilder {

    private final Image image;
    private FitMode   fitMode   = FitMode.CONTAIN;
    private float     width     = 0f;
    private float     height    = 0f;
    private Alignment alignment = Alignment.LEFT;

    ImageBuilder(Image image) {
        this.image = image;
    }

    /** Width in points. Without a height, the height follows from the image's proportions. */
    public ImageBuilder width(float pt) {
        this.width = pt;
        return this;
    }

    /** Height in points. Without a width, the width follows from the image's proportions. */
    public ImageBuilder height(float pt) {
        this.height = pt;
        return this;
    }

    /** Fills the whole width and height, and cuts off what sticks out. */
    public ImageBuilder crop() {
        this.fitMode = FitMode.FILL;
        return this;
    }

    /** Fills the whole width and height, and distorts the image if needed. */
    public ImageBuilder stretch() {
        this.fitMode = FitMode.STRETCH;
        return this;
    }

    public ImageBuilder alignLeft()   { alignment = Alignment.LEFT;   return this; }
    public ImageBuilder alignCenter() { alignment = Alignment.CENTER; return this; }
    public ImageBuilder alignRight()  { alignment = Alignment.RIGHT;  return this; }

    ImageElement build() {
        return new ImageElement(image, fitMode, width, height, alignment, BoxStyle.NONE);
    }
}
