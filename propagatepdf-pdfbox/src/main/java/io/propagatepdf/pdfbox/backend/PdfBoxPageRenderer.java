package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.style.Border.BorderStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.style.TextStyle.Alignment;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import io.propagatepdf.pdfbox.backend.font.FontLoader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Draws the pages of one document. */
final class PdfBoxPageRenderer {

    /** Distance of the control points of a Bézier curve that looks like a quarter circle. */
    private static final float QUARTER_CIRCLE = 0.5523f;

    private final PDDocument  document;
    private final FontLoader  fontLoader;
    private final ImageLoader imageLoader;

    PdfBoxPageRenderer(PDDocument document, FontLoader fontLoader) {
        this.document    = document;
        this.fontLoader  = fontLoader;
        this.imageLoader = new ImageLoader(document);
    }

    void render(ResolvedPage page) throws IOException {
        float height = page.pageSize().heightPt();
        var   pdPage = new PDPage(new PDRectangle(page.pageSize().widthPt(), height));
        document.addPage(pdPage);
        try (var cs = new PDPageContentStream(document, pdPage)) {
            for (var fragment : page.fragments()) renderFragment(fragment, cs, height);
        }
    }

    private void renderFragment(ResolvedFragment fragment, PDPageContentStream cs, float pageH)
            throws IOException {
        switch (fragment) {
            case ResolvedFragment.DrawText t -> renderLineOfText(
                List.of(new TextSpan(t.text(), t.style())), t.style().alignment(), t.x(), t.y(), t.width(), cs, pageH);
            case ResolvedFragment.DrawSpans s -> renderLineOfText(
                s.spans(), s.alignment(), s.x(), s.y(), s.width(), cs, pageH);
            case ResolvedFragment.DrawRect r   -> renderRect(r, cs, pageH);
            case ResolvedFragment.DrawLine l   -> renderLine(l, cs, pageH);
            case ResolvedFragment.DrawPath p   -> renderPath(p, cs, pageH);
            case ResolvedFragment.DrawImage i  -> renderImage(i, cs, pageH);
            case ResolvedFragment.DrawCanvas c -> renderCanvas(c, cs, pageH);
            case ResolvedFragment.PageBoundary ignored ->
                throw new IllegalArgumentException("A page can't contain a page boundary");
        }
    }

    private void renderLineOfText(List<TextSpan> spans, Alignment alignment, float x, float y, float width,
                                  PDPageContentStream cs, float pageH) throws IOException {
        float ascent    = 0f;
        float textWidth = 0f;
        int   spaces    = 0;
        for (var span : spans) {
            ascent     = Math.max(ascent, fontLoader.ascent(span.style()));
            textWidth += fontLoader.widthOf(span.text(), span.style());
            spaces    += (int) span.text().chars().filter(c -> c == ' ').count();
        }
        float free        = width - textWidth;
        float extraSpace  = alignment == Alignment.JUSTIFY && spaces > 0 ? Math.max(free, 0f) / spaces : 0f;
        float currentX    = x + switch (alignment) {
            case LEFT, JUSTIFY -> 0f;
            case CENTER        -> free / 2;
            case RIGHT         -> free;
        };
        float baseline = CoordinateFlip.flipPoint(y + ascent, pageH);
        for (var span : spans) {
            for (var run : fontLoader.runs(span.text(), span.style())) {
                renderRun(run, span.style(), currentX, baseline, extraSpace, cs);
                currentX += fontLoader.widthOf(run, span.style())
                          + extraSpace * run.text().chars().filter(c -> c == ' ').count();
            }
        }
    }

    private void renderRun(FontLoader.Run run, TextStyle style, float x, float baseline, float extraSpace,
                           PDPageContentStream cs) throws IOException {
        if (isInvisible(style.color())) return;
        paint(style.color(), null, cs, () -> {
            cs.beginText();
            cs.setFont(run.font(), style.fontSize());
            cs.setCharacterSpacing(style.letterSpacing());
            cs.newLineAtOffset(x, baseline);
            if (extraSpace > 0f) cs.showTextWithPositioning(widenSpaces(run.text(), extraSpace / style.fontSize()));
            else                 cs.showText(run.text());
            cs.endText();
        });
    }

    /** Splits a text after its spaces and puts extra room there, given in units of the font size. */
    private static Object[] widenSpaces(String text, float extraSpace) {
        var parts = new ArrayList<Object>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ' ') {
                parts.add(text.substring(start, i + 1));
                parts.add(-extraSpace * 1000f);
                start = i + 1;
            }
        }
        if (start < text.length()) parts.add(text.substring(start));
        return parts.toArray();
    }

    private void renderRect(ResolvedFragment.DrawRect r, PDPageContentStream cs, float pageH)
            throws IOException {
        fillAndStroke(r.fill(), r.stroke(), r.strokeWidth(), cs, () -> {
            float y = CoordinateFlip.flipY(r.y(), r.height(), pageH);
            if (r.cornerRadius() > 0f) addRoundedRect(r, y, cs);
            else                       cs.addRect(r.x(), y, r.width(), r.height());
        });
    }

    private static void addRoundedRect(ResolvedFragment.DrawRect r, float y, PDPageContentStream cs)
            throws IOException {
        float rad = Math.min(r.cornerRadius(), Math.min(r.width(), r.height()) / 2f);
        float k   = QUARTER_CIRCLE * rad;
        float x   = r.x();
        float x2  = x + r.width();
        float y2  = y + r.height();

        cs.moveTo(x + rad, y);
        cs.lineTo(x2 - rad, y);
        cs.curveTo(x2 - rad + k, y, x2, y + rad - k, x2, y + rad);
        cs.lineTo(x2, y2 - rad);
        cs.curveTo(x2, y2 - rad + k, x2 - rad + k, y2, x2 - rad, y2);
        cs.lineTo(x + rad, y2);
        cs.curveTo(x + rad - k, y2, x, y2 - rad + k, x, y2 - rad);
        cs.lineTo(x, y + rad);
        cs.curveTo(x, y + rad - k, x + rad - k, y, x + rad, y);
        cs.closePath();
    }

    private void renderLine(ResolvedFragment.DrawLine l, PDPageContentStream cs, float pageH)
            throws IOException {
        fillAndStroke(null, l.color(), l.width(), cs, () -> {
            setDashes(l.style(), l.width(), cs);
            cs.moveTo(l.x1(), CoordinateFlip.flipPoint(l.y1(), pageH));
            cs.lineTo(l.x2(), CoordinateFlip.flipPoint(l.y2(), pageH));
        });
    }

    private static void setDashes(BorderStyle style, float width, PDPageContentStream cs) throws IOException {
        switch (style) {
            case SOLID  -> {}
            case DASHED -> cs.setLineDashPattern(new float[] {width * 4, width * 3}, 0);
            case DOTTED -> {
                cs.setLineCapStyle(1);
                cs.setLineDashPattern(new float[] {0, width * 2}, 0);
            }
        }
    }

    private void renderPath(ResolvedFragment.DrawPath p, PDPageContentStream cs, float pageH)
            throws IOException {
        fillAndStroke(p.fill(), p.stroke(), p.strokeWidth(), cs, () -> {
            cs.setLineJoinStyle(1);
            var first = p.points().get(0);
            cs.moveTo(first.x(), CoordinateFlip.flipPoint(first.y(), pageH));
            for (var point : p.points().subList(1, p.points().size())) {
                cs.lineTo(point.x(), CoordinateFlip.flipPoint(point.y(), pageH));
            }
            if (p.closed()) cs.closePath();
        });
    }

    private void renderImage(ResolvedFragment.DrawImage i, PDPageContentStream cs, float pageH)
            throws IOException {
        var   image = imageLoader.load(i.image());
        float y     = CoordinateFlip.flipY(i.y(), i.height(), pageH);
        if (!i.crop()) {
            cs.drawImage(image, i.x(), y, i.width(), i.height());
            return;
        }
        float scale  = Math.max(i.width() / i.image().widthPt(), i.height() / i.image().heightPt());
        float width  = i.image().widthPt() * scale;
        float height = i.image().heightPt() * scale;
        cs.saveGraphicsState();
        cs.addRect(i.x(), y, i.width(), i.height());
        cs.clip();
        cs.drawImage(image, i.x() - (width - i.width()) / 2, y - (height - i.height()) / 2, width, height);
        cs.restoreGraphicsState();
    }

    private void renderCanvas(ResolvedFragment.DrawCanvas c, PDPageContentStream cs, float pageH)
            throws IOException {
        cs.saveGraphicsState();
        cs.transform(new Matrix(c.scale(), 0, 0, c.scale(), c.x(), CoordinateFlip.flipPoint(c.y(), pageH)));
        for (var fragment : c.drawing()) renderFragment(fragment, cs, 0f);
        cs.restoreGraphicsState();
    }

    @FunctionalInterface
    private interface Drawing {
        void draw() throws IOException;
    }

    private void fillAndStroke(Color fill, Color stroke, float strokeWidth, PDPageContentStream cs,
                               Drawing path) throws IOException {
        boolean fills   = !isInvisible(fill);
        boolean strokes = !isInvisible(stroke) && strokeWidth > 0f;
        if (!fills && !strokes) return;

        paint(fills ? fill : null, strokes ? stroke : null, cs, () -> {
            if (strokes) cs.setLineWidth(strokeWidth);
            path.draw();
            if (fills && strokes) cs.fillAndStroke();
            else if (fills)       cs.fill();
            else                  cs.stroke();
        });
    }

    /** Draws with the given colors and restores the previous settings. */
    private static void paint(Color fill, Color stroke, PDPageContentStream cs, Drawing drawing)
            throws IOException {
        cs.saveGraphicsState();
        if (fill   != null) cs.setNonStrokingColor(fill.r(), fill.g(), fill.b());
        if (stroke != null) cs.setStrokingColor(stroke.r(), stroke.g(), stroke.b());
        if ((fill != null && fill.a() < 1f) || (stroke != null && stroke.a() < 1f)) {
            var state = new PDExtendedGraphicsState();
            if (fill   != null) state.setNonStrokingAlphaConstant(fill.a());
            if (stroke != null) state.setStrokingAlphaConstant(stroke.a());
            cs.setGraphicsStateParameters(state);
        }
        drawing.draw();
        cs.restoreGraphicsState();
    }

    private static boolean isInvisible(Color color) {
        return color == null || color.isTransparent();
    }
}
