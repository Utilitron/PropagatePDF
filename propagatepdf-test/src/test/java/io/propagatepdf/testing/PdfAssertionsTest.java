package io.propagatepdf.testing;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.engine.layout.LayoutEngine;
import io.propagatepdf.model.element.DocumentElement;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.propagatepdf.testing.PdfAssertions.assertThat;
import static io.propagatepdf.testing.PdfAssertions.assertThatPdf;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PdfAssertionsTest {

    private static List<ResolvedPage> resolve(DocumentElement document) {
        return LayoutEngine.defaultEngine().resolve(document);
    }

    private static void assertFails(ThrowingCallable check) {
        assertThatExceptionOfType(AssertionError.class).isThrownBy(check);
    }

    @Test
    void checksPages() {
        var pages = resolve(DocumentFixtures.singlePageHello());

        assertThat(pages).hasPageCount(1).hasAtLeastPages(1)
            .page(0).hasPageSize(PageSizes.A4).hasFragmentCount(1)
                .containsText("world").doesNotContainText("missing")
            .and().hasPageCount(1);

        assertFails(() -> assertThat(pages).hasPageCount(3));
        assertFails(() -> assertThat(pages).hasAtLeastPages(2));
        assertFails(() -> assertThat(pages).page(1));
        assertFails(() -> assertThat(pages).page(0).hasPageSize(PageSizes.A3));
        assertFails(() -> assertThat(pages).page(0).hasFragmentCount(5));
        assertFails(() -> assertThat(pages).page(0).containsText("missing"));
        assertFails(() -> assertThat(pages).page(0).doesNotContainText("world"));
    }

    @Test
    void checksPdfFiles() {
        byte[] pdf = Pdf.document().title("Title").addPage(page -> page.text("Hello")).toBytes();

        assertThatPdf(pdf).isValidPdf().hasPageCount(1).hasTitle("Title").containsText("Hello");

        assertFails(() -> assertThatPdf(new byte[] {1, 2, 3}).isValidPdf());
        assertFails(() -> assertThatPdf(pdf).hasPageCount(2));
        assertFails(() -> assertThatPdf(pdf).hasTitle("Other"));
        assertFails(() -> assertThatPdf(pdf).containsText("Bye"));
    }

    @Test
    void sampleDocumentsHaveTheirPages() {
        assertThat(resolve(DocumentFixtures.multiPageOverflow(120))).hasAtLeastPages(2);
        assertThat(resolve(DocumentFixtures.withHeaderAndFooter())).hasPageCount(2)
            .page(1).containsText("Page 2 of 2").containsText("CONFIDENTIAL");
        assertThat(resolve(DocumentFixtures.keepTogetherSignatureBlock())).hasPageCount(2)
            .page(0).doesNotContainText("Signed by").and()
            .page(1).containsText("Signed by").containsText("Title:");
        assertThat(resolve(DocumentFixtures.tableWithHeaderRepeat())).hasPageCount(2)
            .page(0).containsText("Description").and()
            .page(1).containsText("Description").containsText("Item 80");
    }
}
