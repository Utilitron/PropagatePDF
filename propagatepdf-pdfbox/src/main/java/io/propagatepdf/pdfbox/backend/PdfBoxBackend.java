package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.RenderingBackend;
import io.propagatepdf.engine.layout.EngineConfig;
import io.propagatepdf.engine.layout.LayoutEngine;
import io.propagatepdf.model.element.DocumentElement;
import io.propagatepdf.model.geometry.ResolvedPage;
import io.propagatepdf.pdfbox.backend.font.FontLoader;
import io.propagatepdf.pdfbox.backend.font.FontRegistry;
import io.propagatepdf.pdfbox.backend.font.PdfBoxFontMetrics;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Calendar;
import java.util.List;

/**
 * Writes PDF files with Apache PDFBox. One backend can write any number of documents, also at the
 * same time.
 */
public final class PdfBoxBackend implements RenderingBackend {

    private static final String PRODUCER = "PropagatePDF";

    private final EngineConfig engineConfig;
    private final FontRegistry fonts = new FontRegistry();

    public PdfBoxBackend() {
        this(EngineConfig.DEFAULT);
    }

    public PdfBoxBackend(EngineConfig engineConfig) {
        this.engineConfig = engineConfig;
    }

    /** The fonts that documents may use. Add yours before writing the first document. */
    public FontRegistry fonts() {
        return fonts;
    }

    @Override
    public void render(List<ResolvedPage> pages, OutputStream out) throws IOException {
        try (out; var pdf = new PDDocument()) {
            write(pdf, new FontLoader(pdf, fonts), pages, out);
        }
    }

    @Override
    public void renderFromDocument(DocumentElement document, OutputStream out) throws IOException {
        try (out; var pdf = new PDDocument()) {
            var fontLoader = new FontLoader(pdf, fonts);
            var engine     = LayoutEngine.withConfig(engineConfig, new PdfBoxFontMetrics(fontLoader));
            var pages      = engine.resolve(document);
            pdf.setDocumentInformation(describe(document));
            write(pdf, fontLoader, pages, out);
        }
    }

    private static void write(PDDocument pdf, FontLoader fontLoader, List<ResolvedPage> pages,
                              OutputStream out) throws IOException {
        var renderer = new PdfBoxPageRenderer(pdf, fontLoader);
        for (var page : pages) renderer.render(page);
        pdf.save(out);
    }

    private static PDDocumentInformation describe(DocumentElement document) {
        var info = new PDDocumentInformation();
        if (!document.title().isBlank())    info.setTitle(document.title());
        if (!document.author().isBlank())   info.setAuthor(document.author());
        if (!document.subject().isBlank())  info.setSubject(document.subject());
        if (!document.keywords().isBlank()) info.setKeywords(document.keywords());
        var now = Calendar.getInstance();
        info.setCreator(PRODUCER);
        info.setProducer(PRODUCER);
        info.setCreationDate(now);
        info.setModificationDate(now);
        return info;
    }
}
