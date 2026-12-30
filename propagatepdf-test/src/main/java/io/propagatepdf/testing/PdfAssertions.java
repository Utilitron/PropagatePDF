package io.propagatepdf.testing;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.assertj.core.api.AbstractAssert;
import org.assertj.core.api.Assertions;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Assertions for laid out pages and for finished PDF files.
 *
 * <pre>{@code
 * assertThat(LayoutEngine.defaultEngine().resolve(document))
 *     .hasPageCount(2)
 *     .page(0).containsText("Hello, world!");
 *
 * assertThatPdf(bytes)
 *     .hasPageCount(2)
 *     .hasTitle("My report");
 * }</pre>
 */
public final class PdfAssertions {

    private PdfAssertions() {}

    public static PagesAssert assertThat(List<ResolvedPage> pages) {
        return new PagesAssert(pages);
    }

    public static PdfAssert assertThatPdf(byte[] pdf) {
        return new PdfAssert(pdf);
    }

    public static final class PagesAssert extends AbstractAssert<PagesAssert, List<ResolvedPage>> {

        PagesAssert(List<ResolvedPage> pages) {
            super(pages, PagesAssert.class);
        }

        public PagesAssert hasPageCount(int expected) {
            isNotNull();
            Assertions.assertThat(actual.size()).as("number of pages").isEqualTo(expected);
            return this;
        }

        public PagesAssert hasAtLeastPages(int minimum) {
            isNotNull();
            Assertions.assertThat(actual.size()).as("number of pages").isGreaterThanOrEqualTo(minimum);
            return this;
        }

        /** Checks one page, counted from 0. */
        public PageAssert page(int index) {
            isNotNull();
            Assertions.assertThat(actual.size()).as("number of pages").isGreaterThan(index);
            return new PageAssert(actual.get(index), this);
        }
    }

    public static final class PageAssert extends AbstractAssert<PageAssert, ResolvedPage> {

        private final PagesAssert pages;

        PageAssert(ResolvedPage page, PagesAssert pages) {
            super(page, PageAssert.class);
            this.pages = pages;
        }

        public PageAssert hasPageSize(PageSize expected) {
            Assertions.assertThat(actual.pageSize()).as("size of page " + actual.pageNumber()).isEqualTo(expected);
            return this;
        }

        public PageAssert hasFragmentCount(int expected) {
            Assertions.assertThat(actual.fragments()).as("fragments of page " + actual.pageNumber()).hasSize(expected);
            return this;
        }

        /** Checks that a line of text on the page contains this one. */
        public PageAssert containsText(String expected) {
            Assertions.assertThat(lines()).as("lines of page " + actual.pageNumber())
                .anyMatch(line -> line.contains(expected));
            return this;
        }

        public PageAssert doesNotContainText(String unexpected) {
            Assertions.assertThat(lines()).as("lines of page " + actual.pageNumber())
                .noneMatch(line -> line.contains(unexpected));
            return this;
        }

        /** Goes back to all pages. */
        public PagesAssert and() {
            return pages;
        }

        private List<String> lines() {
            return actual.fragments().stream().flatMap(fragment -> switch (fragment) {
                case ResolvedFragment.DrawText text   -> Stream.of(text.text());
                case ResolvedFragment.DrawSpans spans ->
                    Stream.of(spans.spans().stream().map(TextSpan::text).collect(Collectors.joining()));
                default -> Stream.<String>empty();
            }).toList();
        }
    }

    public static final class PdfAssert extends AbstractAssert<PdfAssert, byte[]> {

        PdfAssert(byte[] pdf) {
            super(pdf, PdfAssert.class);
        }

        public PdfAssert isValidPdf() {
            return check(pdf -> {});
        }

        public PdfAssert hasPageCount(int expected) {
            return check(pdf ->
                Assertions.assertThat(pdf.getNumberOfPages()).as("number of pages").isEqualTo(expected));
        }

        public PdfAssert hasTitle(String expected) {
            return check(pdf ->
                Assertions.assertThat(pdf.getDocumentInformation().getTitle()).as("title").isEqualTo(expected));
        }

        /** Checks the text that can be selected and copied in a PDF viewer. */
        public PdfAssert containsText(String expected) {
            return check(pdf ->
                Assertions.assertThat(new PDFTextStripper().getText(pdf)).as("text").contains(expected));
        }

        @FunctionalInterface
        private interface Check {
            void run(PDDocument pdf) throws IOException;
        }

        private PdfAssert check(Check check) {
            isNotNull();
            try (var pdf = Loader.loadPDF(actual)) {
                check.run(pdf);
            } catch (IOException e) {
                failWithMessage("Not a valid PDF: %s", e.getMessage());
            }
            return this;
        }
    }
}
