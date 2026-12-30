package io.propagatepdf.api.builder;

import io.propagatepdf.api.RenderingBackend;
import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.DocumentElement;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.function.Consumer;

/**
 * Builds a document and writes it. Get one from {@link io.propagatepdf.api.Pdf#document()} for
 * each document. Not thread-safe.
 */
public final class DocumentBuilder {

    private final RenderingBackend  backend;
    private final List<PageBuilder> pages = new ArrayList<>();

    private PageSize pageSize = PageSizes.A4;
    private float    marginPt = 36f;
    private String   title    = "";
    private String   author   = "";
    private String   subject  = "";
    private String   keywords = "";

    public DocumentBuilder() {
        this(null);
    }

    /**
     * @param backend  what writes the document; {@code null} for the one on the classpath
     */
    public DocumentBuilder(RenderingBackend backend) {
        this.backend = backend;
    }

    /** Sets the size of the pages. The default is A4. */
    public DocumentBuilder pageSize(PageSize size) {
        this.pageSize = Objects.requireNonNull(size, "size");
        return this;
    }

    /** Sets the margin on all four sides, in points. The default is 36, half an inch. */
    public DocumentBuilder margin(float points) {
        if (points < 0) throw new IllegalArgumentException("margin must be >= 0, got: " + points);
        this.marginPt = points;
        return this;
    }

    public DocumentBuilder title(String title) {
        this.title = Objects.requireNonNullElse(title, "");
        return this;
    }

    public DocumentBuilder author(String author) {
        this.author = Objects.requireNonNullElse(author, "");
        return this;
    }

    public DocumentBuilder subject(String subject) {
        this.subject = Objects.requireNonNullElse(subject, "");
        return this;
    }

    public DocumentBuilder keywords(String keywords) {
        this.keywords = Objects.requireNonNullElse(keywords, "");
        return this;
    }

    /** Adds content that starts on a new page. Long content continues on more pages. */
    public DocumentBuilder addPage(Consumer<PageBuilder> configurator) {
        var page = new PageBuilder();
        configurator.accept(page);
        pages.add(page);
        return this;
    }

    /**
     * Writes the document to a file, and creates the folders it is in.
     *
     * @throws UncheckedIOException if the file can't be written
     */
    public void buildPdf(Path file) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.write(file, toBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write PDF to: " + file, e);
        }
    }

    public void buildPdf(String file) {
        buildPdf(Path.of(file));
    }

    /**
     * Writes the document to a stream and closes the stream.
     *
     * @throws UncheckedIOException if writing fails
     */
    public void buildPdf(OutputStream out) {
        try (out) {
            var document = buildDocumentElement();
            (backend != null ? backend : findBackend()).renderFromDocument(document, out);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write the PDF", e);
        }
    }

    /** Writes the document to memory. */
    public byte[] toBytes() {
        var out = new ByteArrayOutputStream();
        buildPdf(out);
        return out.toByteArray();
    }

    /** Builds the document without writing it, for example to test its layout. */
    public DocumentElement buildDocumentElement() {
        if (pages.isEmpty()) {
            throw new IllegalStateException(
                "DocumentBuilder: no pages have been added. Call addPage() at least once.");
        }
        return new DocumentElement(pageSize, marginPt, title, author, subject, keywords,
            pages.stream().map(PageBuilder::build).toList());
    }

    private static RenderingBackend findBackend() {
        return ServiceLoader.load(RenderingBackend.class).findFirst()
            // In some servers the thread's class loader doesn't see the application's libraries
            .or(() -> ServiceLoader.load(RenderingBackend.class, DocumentBuilder.class.getClassLoader()).findFirst())
            .orElseThrow(() -> new IllegalStateException(
                "No RenderingBackend found. Add propagatepdf-pdfbox as a dependency, "
                + "or pass a backend to Pdf.document(backend)."));
    }
}
