package io.propagatepdf.pdfbox.backend.font;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.pdfbox.backend.PdfBoxBackend;
import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static io.propagatepdf.testing.PdfAssertions.assertThatPdf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class FontsTest {

    /** Comes with PDFBox, so the tests don't depend on the fonts of the computer. */
    private static byte[] liberationSans() throws IOException {
        try (var in = FontsTest.class.getResourceAsStream("/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf")) {
            return in.readAllBytes();
        }
    }

    private static byte[] write(PdfBoxBackend backend, String text, String family) {
        return Pdf.document(backend).addPage(page -> page.text(text).fontFamily(family)).toBytes();
    }

    private static List<String> fontsOf(byte[] pdf) throws IOException {
        var names = new ArrayList<String>();
        try (var document = Loader.loadPDF(pdf)) {
            var resources = document.getPage(0).getResources();
            for (var name : resources.getFontNames()) names.add(resources.getFont(name).getName());
        }
        return names;
    }

    @Test
    void aRegisteredFontIsStoredInTheDocument() throws IOException {
        var backend = new PdfBoxBackend();
        backend.fonts().register("Brand", liberationSans());

        byte[] pdf = write(backend, "Hello \u0416 \u03a9", "brand");

        assertThatPdf(pdf).containsText("Hello \u0416 \u03a9");
        assertThat(fontsOf(pdf)).singleElement().asString().endsWith("LiberationSans");
        assertThat(pdf.length).as("only the used characters are stored").isLessThan(60_000);
    }

    @Test
    void aFallbackFontWritesWhatTheFontOfTheTextLacks() throws IOException {
        var backend = new PdfBoxBackend();
        backend.fonts().register("Brand", liberationSans()).fallback("Brand").useSystemFonts(false);

        byte[] pdf = write(backend, "Price in \u0416: 5", "Helvetica");

        assertThatPdf(pdf).containsText("Price in \u0416: 5");
        assertThat(fontsOf(pdf)).hasSize(2).contains("Helvetica");
    }

    @Test
    void charactersWithoutAFontDoNotStopTheDocument() {
        var backend = new PdfBoxBackend();
        backend.fonts().useSystemFonts(false);

        assertThatPdf(write(backend, "caf\u00e9\t\u4e2d x\u200by non\u2011break\u00a0space", "Helvetica"))
            .containsText("caf\u00e9 ? xy non-break");
    }

    @Test
    void installedFontsWriteWhatNoOtherFontHas() {
        assumeFalse(SystemFonts.withCharacter(0x4e2d).isEmpty(), "no installed font has Chinese characters");

        assertThatPdf(write(new PdfBoxBackend(), "Name: \u4e2d\u6587", "Helvetica"))
            .containsText("Name: \u4e2d\u6587");
    }

    @Test
    void anUnknownFamilyFallsBackToHelvetica() throws IOException {
        assertThat(fontsOf(write(new PdfBoxBackend(), "Hello", "No such font"))).containsExactly("Helvetica");
    }
}
