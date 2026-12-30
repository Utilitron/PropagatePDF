package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.builder.PageBuilder;
import io.propagatepdf.api.style.Border.BorderStyle;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.geometry.Point;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static io.propagatepdf.testing.PdfAssertions.assertThatPdf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Turns pages into pictures and looks at the color of single points. */
class DrawingTest {

    private static final Color RED  = Color.fromHex("#ff0000");
    private static final Color BLUE = Color.fromHex("#0000ff");
    private static final int   WHITE_RGB = 0xffffff;

    /** A page of 200 by 200 points without margin content, one pixel for each point. */
    private static byte[] pdf(Consumer<PageBuilder> page) {
        return Pdf.document().pageSize(new PageSize(200, 200)).margin(10).addPage(page).toBytes();
    }

    private static BufferedImage picture(byte[] pdf) throws IOException {
        try (var document = Loader.loadPDF(pdf)) {
            return new PDFRenderer(document).renderImage(0);
        }
    }

    private static int rgb(BufferedImage picture, int x, int y) {
        return picture.getRGB(x, y) & 0xffffff;
    }

    private static byte[] imageFile(String format, int width, int height, int leftRgb, int rightRgb) throws IOException {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++) image.setRGB(x, y, x < width / 2 ? leftRgb : rightRgb);
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    private static List<TextPosition> letters(byte[] pdf) throws IOException {
        var letters = new ArrayList<TextPosition>();
        try (var document = Loader.loadPDF(pdf)) {
            new PDFTextStripper() {
                @Override protected void processTextPosition(TextPosition letter) { letters.add(letter); }
            }.getText(document);
        }
        return letters;
    }

    @Test
    void canvasShapesAreWhereTheyWerePut() throws IOException {
        var picture = picture(pdf(page -> page.canvas(100, 100, canvas -> {
            canvas.rect(0, 0, 20, 20, RED);
            canvas.polygon(List.of(new Point(50, 50), new Point(90, 50), new Point(90, 90), new Point(50, 90)), BLUE);
            canvas.line(0, 40, 40, 40, 4, BLUE);
            canvas.polyline(List.of(new Point(0, 95), new Point(20, 95), new Point(20, 70)), 4, RED);
        })));

        assertThat(rgb(picture, 20, 20)).isEqualTo(0xff0000);
        assertThat(rgb(picture, 40, 20)).isEqualTo(WHITE_RGB);
        assertThat(rgb(picture, 80, 80)).isEqualTo(0x0000ff);
        assertThat(rgb(picture, 30, 50)).isEqualTo(0x0000ff);
        assertThat(rgb(picture, 30, 85)).isEqualTo(0xff0000);
    }

    @Test
    void canvasTextIsPlacedByItsAlignment() throws IOException {
        for (var alignment : List.of(TextStyle.Alignment.LEFT, TextStyle.Alignment.CENTER, TextStyle.Alignment.RIGHT)) {
            var letters = letters(pdf(page -> page.canvas(180, 100, canvas ->
                canvas.text("label", 90, 50, TextStyle.BODY.withAlignment(alignment)))));
            float start = letters.get(0).getXDirAdj();
            var   last  = letters.get(letters.size() - 1);
            float end   = last.getXDirAdj() + last.getWidthDirAdj();
            float anchor = switch (alignment) {
                case RIGHT  -> end;
                case CENTER -> (start + end) / 2;
                default     -> start;
            };
            assertThat(anchor).as(alignment.name()).isCloseTo(100f, within(0.1f));
            assertThat(letters.get(0).getYDirAdj()).isCloseTo(60f, within(0.1f));
        }
    }

    @Test
    void transparentColorsMixWithWhatIsBelow() throws IOException {
        var picture = picture(pdf(page -> page.canvas(100, 100, canvas -> {
            canvas.rect(0, 0, 50, 50, RED.withAlpha(0.5f));
            canvas.rect(50, 50, 50, 50, RED.withAlpha(0f));
            canvas.rect(50, 0, 50, 50, BLUE);
        })));

        int mixed = rgb(picture, 30, 30);
        assertThat(mixed >> 16).isEqualTo(0xff);
        assertThat(mixed & 0xff).isBetween(0x7c, 0x83);
        assertThat(rgb(picture, 90, 90)).isEqualTo(WHITE_RGB);
        assertThat(rgb(picture, 90, 30)).as("opacity ends with its shape").isEqualTo(0x0000ff);
    }

    @Test
    void dashedLinesHaveGaps() throws IOException {
        for (var style : List.of(BorderStyle.DASHED, BorderStyle.DOTTED)) {
            var picture = picture(pdf(page -> page.canvas(180, 20, canvas ->
                canvas.line(0, 10, 180, 10, 4, BLUE, style))));
            int blue = 0, white = 0;
            for (int x = 10; x < 190; x++) {
                if (rgb(picture, x, 20) == 0x0000ff) blue++;
                if (rgb(picture, x, 20) == WHITE_RGB) white++;
            }
            assertThat(blue).as(style.name()).isGreaterThan(30);
            if (style == BorderStyle.DASHED) assertThat(white).isGreaterThan(30);
        }
    }

    @Test
    void imagesFitCropOrStretch() throws IOException {
        for (var format : List.of("png", "jpg")) {
            var image = Image.of(imageFile(format, 80, 40, 0xff0000, 0x0000ff));

            var fitted = picture(pdf(page -> page.image(image).width(100)));
            assertThat(rgb(fitted, 20, 15) >> 16).isGreaterThan(0xf0);
            assertThat(rgb(fitted, 100, 55) & 0xff).isGreaterThan(0xf0);
            assertThat(rgb(fitted, 60, 65)).isEqualTo(WHITE_RGB);

            var cropped = picture(pdf(page -> page.image(image).width(60).height(60).crop()));
            assertThat(rgb(cropped, 15, 65) >> 16).isGreaterThan(0xf0);
            assertThat(rgb(cropped, 65, 15) & 0xff).isGreaterThan(0xf0);
            assertThat(rgb(cropped, 75, 30)).isEqualTo(WHITE_RGB);

            var stretched = picture(pdf(page -> page.image(image).width(60).height(100).stretch()));
            assertThat(rgb(stretched, 15, 105) >> 16).isGreaterThan(0xf0);
        }
    }

    @Test
    void anImageIsStoredOnceAndABackendCanBeUsedAgain() throws IOException {
        var image   = Image.of(imageFile("png", 30, 30, 0xff0000, 0xff0000));
        var backend = new PdfBoxBackend();
        for (int i = 0; i < 2; i++) {
            byte[] pdf = Pdf.document(backend).addPage(page -> {
                page.image(image);
                page.image(Image.of(image.bytes()));
                page.text("text");
            }).toBytes();
            try (var document = Loader.loadPDF(pdf)) {
                var resources = document.getPage(0).getResources();
                int images = 0;
                for (COSName name : resources.getXObjectNames()) {
                    if (resources.getXObject(name) instanceof PDImageXObject) images++;
                }
                assertThat(images).isEqualTo(1);
            }
            assertThatPdf(pdf).containsText("text");
        }
    }

    @Test
    void oneBackendWritesDocumentsAtTheSameTime() {
        var backend = new PdfBoxBackend();
        java.util.stream.IntStream.range(0, 40).parallel().forEach(i ->
            assertThatPdf(Pdf.document(backend).addPage(page -> page.text("Document " + i)).toBytes())
                .containsText("Document " + i));
    }

    @Test
    void justifiedLinesReachBothEdgesExceptTheLast() throws IOException {
        byte[] pdf = pdf(page -> page.text(
            "Some words that need more than one line of this small page to be shown in full").alignJustify());

        var letters = letters(pdf);
        var ends = new java.util.TreeMap<Integer, Float>();
        for (var letter : letters) {
            if (!letter.getUnicode().isBlank()) {
                ends.merge(Math.round(letter.getYDirAdj()), letter.getXDirAdj() + letter.getWidthDirAdj(), Math::max);
            }
        }
        assertThat(ends.size()).isGreaterThan(1);
        var last = ends.pollLastEntry();
        assertThat(ends.values()).allSatisfy(end -> assertThat(end).isCloseTo(190f, within(0.5f)));
        assertThat(last.getValue()).isLessThan(185f);
        assertThatPdf(pdf).containsText("Some words that");
    }

    @Test
    void mixedSizesShareABaseline() throws IOException {
        var letters = letters(pdf(page -> page.text("big").fontSize(24).span("small").fontSize(8)));
        assertThat(letters).extracting(TextPosition::getYDirAdj).allSatisfy(y ->
            assertThat(y).isCloseTo(letters.get(0).getYDirAdj(), within(0.01f)));
    }
}
