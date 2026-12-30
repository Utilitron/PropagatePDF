package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.*;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PdfBoxBackend")
class PdfBoxBackendTest {

    private static final float MARGIN = 36f;

    /** Renders a DocumentElement to bytes using PdfBoxBackend. */
    private byte[] render(DocumentElement doc) throws IOException {
        var backend = new PdfBoxBackend();
        var out     = new ByteArrayOutputStream();
        backend.renderFromDocument(doc, out);
        return out.toByteArray();
    }

    /** Parses rendered bytes into a PDDocument. Caller must close it. */
    private PDDocument parse(byte[] bytes) throws IOException {
        return Loader.loadPDF(bytes);
    }

    /** Extracts all text from all pages of a document. */
    private String extractText(byte[] bytes) throws IOException {
        try (var doc = parse(bytes)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private DocumentElement singlePageDoc(LayoutElement... bodyChildren) {
        var body = ColumnElement.of(List.of(bodyChildren));
        var page = new PageElement(null, null, body, null, 0f);
        return new DocumentElement(
            PageSizes.A4, MARGIN, "Test", "Author", "", "", List.of(page));
    }

    @Test
    @DisplayName("renders a single-page document to valid PDF bytes")
    void singlePage_validPdf() throws IOException {
        var doc   = singlePageDoc(TextElement.of("Hello, PropagatePDF!"));
        var bytes = render(doc);

        assertThat(bytes).isNotEmpty();
        // PDF magic bytes: %PDF-
        assertThat(bytes[0]).isEqualTo((byte) '%');
        assertThat(bytes[1]).isEqualTo((byte) 'P');
        assertThat(bytes[2]).isEqualTo((byte) 'D');
        assertThat(bytes[3]).isEqualTo((byte) 'F');
    }

    @Test
    @DisplayName("PDFBox can parse the rendered PDF without error")
    void renderedPdf_isWellFormed() throws IOException {
        var doc   = singlePageDoc(TextElement.of("Well-formed document"));
        var bytes = render(doc);

        assertThatCode(() -> {
            try (var parsed = parse(bytes)) {
                assertThat(parsed.getNumberOfPages()).isEqualTo(1);
            }
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("text content is extractable from the rendered PDF")
    void textContent_isExtractable() throws IOException {
        var doc   = singlePageDoc(TextElement.of("Extractable content"));
        var text  = extractText(render(doc));

        assertThat(text).contains("Extractable content");
    }

    @Test
    @DisplayName("explicit page break produces two pages in the output PDF")
    void explicitPageBreak_twoPages() throws IOException {
        var doc = singlePageDoc(
            TextElement.of("Page one"),
            new PageBreakElement(),
            TextElement.of("Page two")
        );

        try (var parsed = parse(render(doc))) {
            assertThat(parsed.getNumberOfPages()).isEqualTo(2);
        }
    }

    @Test
    @DisplayName("two page elements produce at least two pages in the output PDF")
    void twoPageElements_atLeastTwoPages() throws IOException {
        var body1 = ColumnElement.of(TextElement.of("Page 1"));
        var body2 = ColumnElement.of(TextElement.of("Page 2"));
        var page1 = new PageElement(null, null, body1, null, 0f);
        var page2 = new PageElement(null, null, body2, null, 0f);
        var doc   = new DocumentElement(
            PageSizes.A4, MARGIN, "doc", "", "", "", List.of(page1, page2));

        try (var parsed = parse(render(doc))) {
            assertThat(parsed.getNumberOfPages()).isGreaterThanOrEqualTo(2);
        }
    }

    @Test
    @DisplayName("rendered page has the correct width and height in points")
    void renderedPage_correctDimensions() throws IOException {
        var doc = singlePageDoc(TextElement.of("Size check"));

        try (var parsed = parse(render(doc))) {
            var mediaBox = parsed.getPage(0).getMediaBox();
            assertThat(mediaBox.getWidth()).isCloseTo(PageSizes.A4.widthPt(), within(1f));
            assertThat(mediaBox.getHeight()).isCloseTo(PageSizes.A4.heightPt(), within(1f));
        }
    }

    @Test
    @DisplayName("Letter-size document produces a Letter-size page")
    void letterSize_correctDimensions() throws IOException {
        var body = ColumnElement.of(TextElement.of("Letter"));
        var page = new PageElement(null, null, body, null, 0f);
        var doc  = new DocumentElement(
            PageSizes.LETTER, MARGIN, "", "", "", "", List.of(page));

        try (var parsed = parse(render(doc))) {
            var mediaBox = parsed.getPage(0).getMediaBox();
            assertThat(mediaBox.getWidth()).isCloseTo(PageSizes.LETTER.widthPt(), within(1f));
            assertThat(mediaBox.getHeight()).isCloseTo(PageSizes.LETTER.heightPt(), within(1f));
        }
    }

    @Test
    @DisplayName("document title is written to the PDF information dictionary")
    void documentTitle_isInMetadata() throws IOException {
        var body = ColumnElement.of(TextElement.of("content"));
        var page = new PageElement(null, null, body, null, 0f);
        var doc  = new DocumentElement(
            PageSizes.A4, MARGIN, "My Report Title", "Jane Doe", "", "", List.of(page));

        try (var parsed = parse(render(doc))) {
            assertThat(parsed.getDocumentInformation().getTitle())
                .isEqualTo("My Report Title");
            assertThat(parsed.getDocumentInformation().getAuthor())
                .isEqualTo("Jane Doe");
        }
    }

    @Test
    @DisplayName("multiple text elements on a single page are all extractable")
    void multipleTextElements_allExtractable() throws IOException {
        var doc  = singlePageDoc(
            TextElement.of("First paragraph."),
            SpacerElement.md(),
            TextElement.of("Second paragraph."),
            SpacerElement.md(),
            TextElement.of("Third paragraph.")
        );
        var text = extractText(render(doc));

        assertThat(text)
            .contains("First paragraph.")
            .contains("Second paragraph.")
            .contains("Third paragraph.");
    }

    @Test
    @DisplayName("column with spacing renders without error")
    void columnWithSpacing_rendersOk() throws IOException {
        var col = ColumnElement.of(
            List.of(TextElement.of("A"), TextElement.of("B"))
        ).withSpacing(12f);
        var doc = singlePageDoc(col);

        assertThatCode(() -> extractText(render(doc)))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("KeepTogetherElement produces a parseable PDF")
    void keepTogether_parseableOutput() throws IOException {
        var keeper = KeepTogetherElement.of(
            ColumnElement.of(
                TextElement.of("Keep this block together"),
                SpacerElement.sm(),
                TextElement.of("It should not split across a page break")
            )
        );
        var doc = singlePageDoc(keeper);

        assertThatCode(() -> {
            try (var parsed = parse(render(doc))) {
                assertThat(parsed.getNumberOfPages()).isGreaterThanOrEqualTo(1);
            }
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("render(List<ResolvedPage>, OutputStream) overload also produces valid PDF")
    void renderFromPages_validPdf() throws IOException {
        // Manually construct a minimal ResolvedPage to test the non-document overload
        var textFrag = new ResolvedFragment.DrawText(
            36f, 36f, 200f, 14f, "Minimal fragment", TextStyle.BODY);
        var page  = new ResolvedPage(PageSizes.A4, 1, List.of(textFrag));

        var backend = new PdfBoxBackend();
        var out     = new ByteArrayOutputStream();
        backend.render(List.of(page), out);

        var bytes = out.toByteArray();
        assertThat(bytes[0]).isEqualTo((byte) '%');
        assertThat(bytes[1]).isEqualTo((byte) 'P');

        try (var parsed = Loader.loadPDF(bytes)) {
            assertThat(parsed.getNumberOfPages()).isEqualTo(1);
        }
    }
}
