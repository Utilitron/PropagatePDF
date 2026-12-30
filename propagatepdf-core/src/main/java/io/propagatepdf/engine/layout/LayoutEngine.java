package io.propagatepdf.engine.layout;

import io.propagatepdf.engine.paginator.FragmentSlicer;
import io.propagatepdf.engine.paginator.PageTokenSubstitutor;
import io.propagatepdf.engine.validator.DocumentValidator;
import io.propagatepdf.model.element.DocumentElement;
import io.propagatepdf.model.geometry.ResolvedPage;

import java.util.List;

/**
 * Turns a {@link DocumentElement} into pages of positioned drawing commands.
 *
 * <p>The document is checked first. Its elements then place themselves one after another into a
 * flat list with a marker wherever a new page starts. That list is cut into pages, and page
 * numbers are filled in last, when the number of pages is known.
 *
 * <p>An engine can be shared between threads.
 */
public final class LayoutEngine {

    private static final System.Logger LOG = System.getLogger(LayoutEngine.class.getName());

    private static final LayoutEngine DEFAULT =
        new LayoutEngine(EngineConfig.DEFAULT, FontMetrics.stub());

    private final EngineConfig config;
    private final FontMetrics  fontMetrics;

    private LayoutEngine(EngineConfig config, FontMetrics fontMetrics) {
        this.config      = config;
        this.fontMetrics = fontMetrics;
    }

    /** An engine that estimates text sizes. It needs no fonts, which suits tests. */
    public static LayoutEngine defaultEngine() {
        return DEFAULT;
    }

    public static LayoutEngine withConfig(EngineConfig config, FontMetrics fontMetrics) {
        return new LayoutEngine(config, fontMetrics);
    }

    /**
     * @return the pages in order; never empty
     * @throws LayoutException if the document can't be laid out, or if it has a problem and
     *                         strict validation is on
     */
    public List<ResolvedPage> resolve(DocumentElement document) {
        new DocumentValidator(config).validate(document);

        var ctx       = new LayoutContext(document.pageSize(), document.marginPt(), fontMetrics);
        var fragments = document.resolve(ctx.remainingPageSpace(), ctx);

        var pages = FragmentSlicer.slice(fragments, document.pageSizeOf(document.pages().get(0)));
        if (config.totalPagesKnownAfterResolve()) {
            pages = PageTokenSubstitutor.substitute(pages, pages.size());
        }
        LOG.log(System.Logger.Level.DEBUG, "Laid out {0} page(s)", pages.size());
        return pages;
    }
}
