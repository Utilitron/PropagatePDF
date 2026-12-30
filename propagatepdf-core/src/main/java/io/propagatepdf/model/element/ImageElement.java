package io.propagatepdf.model.element;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.style.BoxStyle;
import io.propagatepdf.api.style.TextStyle.Alignment;
import io.propagatepdf.engine.layout.LayoutContext;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.SizeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * An image. It stays on one page, and is made smaller when it is larger than the room there.
 *
 * @param explicitWidth   wanted width in points; 0 to follow from the height or the image
 * @param explicitHeight  wanted height in points; 0 to follow from the width or the image
 * @param alignment       where the image stands when it is narrower than its room
 */
public record ImageElement(
    Image     image,
    FitMode   fitMode,
    float     explicitWidth,
    float     explicitHeight,
    Alignment alignment,
    BoxStyle  boxStyle
) implements LayoutElement {

    public ImageElement {
        if (image == null) throw new NullPointerException("ImageElement.image");
        if (explicitWidth < 0 || explicitHeight < 0)
            throw new IllegalArgumentException("The size of an image must be >= 0");
        if (boxStyle == null) boxStyle = BoxStyle.NONE;
    }

    /** An image at its own size. */
    public static ImageElement of(Image image) {
        return new ImageElement(image, FitMode.CONTAIN, 0f, 0f, Alignment.LEFT, BoxStyle.NONE);
    }

    @Override
    public float measure(SizeConstraint constraint, LayoutContext ctx) {
        return size(constraint, ctx).height() + boxStyle.verticalOverhead();
    }

    @Override
    public List<ResolvedFragment> resolve(SizeConstraint constraint, LayoutContext ctx) {
        var   size   = size(constraint, ctx);
        float height = size.height() + boxStyle.verticalOverhead();
        var   result = new ArrayList<ResolvedFragment>();
        if (!ctx.fits(height) && !ctx.atPageTop()) PageSplitter.newPage(result, ctx);

        float left = ctx.cursorX() + boxStyle.margin().left();
        float top  = ctx.pageY() + boxStyle.margin().top();
        BoxPainter.addBox(result, boxStyle, left, top,
            constraint.widthPt() - boxStyle.margin().horizontal(),
            top + size.height() + boxStyle.padding().vertical());

        float share = switch (alignment) {
            case LEFT, JUSTIFY -> 0f;
            case CENTER        -> 0.5f;
            case RIGHT         -> 1f;
        };
        float free = boxStyle.innerWidth(constraint.widthPt()) - size.width();
        result.add(new ResolvedFragment.DrawImage(left + boxStyle.padding().left() + free * share,
            top + boxStyle.padding().top(), size.width(), size.height(), image, fitMode == FitMode.FILL));
        ctx.advanceCursor(height);
        return result;
    }

    private record Size(float width, float height) {}

    private Size size(SizeConstraint constraint, LayoutContext ctx) {
        float aspect = image.widthPt() / image.heightPt();
        float width  = explicitWidth  > 0 ? explicitWidth
                     : explicitHeight > 0 ? explicitHeight * aspect : image.widthPt();
        float height = explicitHeight > 0 ? explicitHeight : width / aspect;

        if (fitMode == FitMode.CONTAIN) {
            width  = Math.min(width, height * aspect);
            height = width / aspect;
        }
        float shrink = Math.min(1f, Math.min(
            boxStyle.innerWidth(constraint.widthPt()) / width,
            (ctx.bodyHeight() - boxStyle.verticalOverhead()) / height));
        return new Size(width * shrink, height * shrink);
    }

    /** What happens when both a width and a height are set and the image has other proportions. */
    public enum FitMode {
        /** The image is as large as fits into both. */
        CONTAIN,
        /** The image fills both and loses what sticks out. */
        FILL,
        /** The image is distorted. */
        STRETCH
    }
}
