package io.propagatepdf.api;

import io.propagatepdf.engine.layout.LayoutEngine;
import io.propagatepdf.model.element.DocumentElement;
import io.propagatepdf.model.geometry.ResolvedPage;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Turns laid out pages into a finished file. The {@code propagatepdf-pdfbox} module has the
 * implementation that writes PDF. Implementations must be safe to share between threads.
 */
@FunctionalInterface
public interface RenderingBackend {

    /**
     * Draws the pages and closes the stream.
     */
    void render(List<ResolvedPage> pages, OutputStream out) throws IOException;

    /**
     * Lays out a document and draws it. The default measures text with
     * {@link io.propagatepdf.engine.layout.FontMetrics#stub() rough estimates}; a backend that
     * knows its fonts should override this and lay the document out with their real sizes.
     */
    default void renderFromDocument(DocumentElement document, OutputStream out) throws IOException {
        render(LayoutEngine.defaultEngine().resolve(document), out);
    }
}
