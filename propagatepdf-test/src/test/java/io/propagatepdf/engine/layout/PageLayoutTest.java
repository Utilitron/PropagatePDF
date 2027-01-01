package io.propagatepdf.engine.layout;

import io.propagatepdf.api.Image;
import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.builder.PageBuilder;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedFragment.*;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static io.propagatepdf.testing.PdfAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What a page looks like, built with the builders and measured with stand-in font sizes. */
class PageLayoutTest {

    private static final float MARGIN = 36f;
    private static final float BOTTOM = PageSizes.A4.heightPt() - MARGIN;

    private static List<ResolvedPage> layOut(Consumer<PageBuilder> page) {
        return LayoutEngine.defaultEngine().resolve(Pdf.document().addPage(page).buildDocumentElement());
    }

    private static <T extends ResolvedFragment> List<T> all(ResolvedPage page, Class<T> type) {
        return page.fragments().stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void stylesOfOneTextShareItsLines() {
        var page = layOut(p -> p.text("Plain ").span("bold").bold().span(" and plain")).get(0);

        var lines = all(page, DrawSpans.class);
        assertThat(lines).hasSize(1);
        assertThat(lines.get(0).spans().stream().map(TextSpan::text).collect(Collectors.joining()))
            .isEqualTo("Plain bold and plain");
    }

    @Test
    void longMixedTextWrapsInsideTheMargins() {
        var page = layOut(p -> {
            var text = p.text("Start ");
            for (int i = 0; i < 60; i++) text.span("word" + i + " ").bold().span("and ");
        }).get(0);

        var lines = all(page, DrawSpans.class);
        assertThat(lines.size()).isGreaterThan(1);
        for (var line : lines) {
            float width = 0;
            for (var span : line.spans()) width += FontMetrics.stub().stringWidth(span.text(), span.style());
            assertThat(width).isLessThanOrEqualTo(line.width() + 0.01f);
        }
    }

    @Test
    void contentOfACellNarrowerThanItsPaddingHasNoNegativeSize() throws Exception {
        var png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(50, 40, BufferedImage.TYPE_INT_RGB), "png", png);
        var page = layOut(p -> p.table(table -> {
            table.columns(columns -> columns.fixed(1).fixed(500)).cellPadding(5);
            table.body(body -> {
                body.cell().image(Image.of(png.toByteArray()));
                body.cell().text("beside it");
            });
        })).get(0);

        assertThat(all(page, DrawImage.class)).singleElement().satisfies(image -> {
            assertThat(image.width()).isNotNegative();
            assertThat(image.height()).isNotNegative();
        });
    }

    @Test
    void everyPageHasItsOwnSizeAndMargin() {
        var pages = LayoutEngine.defaultEngine().resolve(Pdf.document()
            .addPage(p -> p.text("first"))
            .addPage(p -> p.pageSize(PageSizes.A4.landscape()).margin(72).text("second"))
            .addPage(p -> p.text("third"))
            .buildDocumentElement());

        assertThat(pages).hasPageCount(3)
            .page(0).hasPageSize(PageSizes.A4).and()
            .page(1).hasPageSize(PageSizes.A4.landscape()).and()
            .page(2).hasPageSize(PageSizes.A4);
        assertThat(all(pages.get(1), DrawText.class).get(0)).satisfies(text -> {
            assertThat(text.x()).isEqualTo(72f);
            assertThat(text.y()).isEqualTo(72f);
            assertThat(text.width()).isCloseTo(PageSizes.A4.heightPt() - 144f, within(0.1f));
        });
        assertThat(all(pages.get(2), DrawText.class).get(0).x()).isEqualTo(MARGIN);
    }

    @Test
    void aBackgroundSurroundsItsTextAndContinuesOnTheNextPage() {
        var pages = layOut(p -> p.column(c -> {
            c.background(Color.GRAY_200).padding(10);
            for (int i = 0; i < 90; i++) c.text("line " + i);
        }));

        assertThat(pages).hasPageCount(2);
        for (var page : pages) {
            var boxes = all(page, DrawRect.class);
            assertThat(boxes).hasSize(1);
            var box = boxes.get(0);
            assertThat(box.y() + box.height()).isLessThanOrEqualTo(BOTTOM + 0.1f);
            assertThat(page.fragments().get(0)).as("the background is painted first").isSameAs(box);
            assertThat(all(page, DrawText.class)).allSatisfy(text -> {
                assertThat(text.y()).isGreaterThanOrEqualTo(box.y() - 0.1f);
                assertThat(text.y() + text.height()).isLessThanOrEqualTo(box.y() + box.height() + 0.1f);
            });
        }
    }

    @Test
    void aBorderIsDrawnAroundAColumn() {
        var page = layOut(p -> p.column(c -> {
            c.border(1, Color.BLACK).padding(4);
            c.text("inside");
        })).get(0);

        assertThat(all(page, DrawLine.class)).hasSize(4);
    }

    @Test
    void aRowTallerThanThePageKeepsAllItsLines() {
        var pages = layOut(p -> {
            p.row(row -> {
                row.item().column(c -> { for (int i = 0; i < 150; i++) c.text("left" + i + "."); });
                row.item().text("right");
            });
            p.text("after");
        });

        var lines = pages.stream().flatMap(page -> all(page, DrawText.class).stream()).toList();
        for (int i = 0; i < 150; i++) {
            String expected = "left" + i + ".";
            assertThat(lines.stream().filter(line -> line.text().equals(expected))).hasSize(1);
        }
        assertThat(lines).allSatisfy(line -> {
            assertThat(line.y()).isGreaterThanOrEqualTo(MARGIN - 0.1f);
            assertThat(line.y() + line.height()).isLessThanOrEqualTo(BOTTOM + 0.1f);
        });
        assertThat(pages).page(pages.size() - 1).containsText("after");
    }

    @Test
    void aTableHeaderThatFillsThePageDoesNotRepeatForever() {
        var pages = layOut(p -> p.table(table -> {
            table.columns(c -> c.relative(1));
            table.header(h -> h.cell().column(c -> { for (int i = 0; i < 100; i++) c.text("header"); }));
            table.body(b -> b.cell().text("row 1"));
            table.body(b -> b.cell().text("row 2"));
        }));

        assertThat(pages.size()).isLessThan(8);
        assertThat(pages).page(pages.size() - 1).containsText("row 2");
    }

    @Test
    void fixedColumnsKeepTheirWidth() {
        var page = layOut(p -> p.table(table -> {
            table.columns(c -> c.fixed(100).relative(1).relative(1));
            table.body(b -> { b.cell().text("a"); b.cell().text("b"); b.cell().text("c"); });
        })).get(0);

        float rest = (PageSizes.A4.widthPt() - 2 * MARGIN - 100) / 2;
        assertThat(all(page, DrawText.class)).extracting(DrawText::x)
            .usingElementComparator((a, b) -> Math.abs(a - b) < 0.1f ? 0 : 1)
            .containsExactly(MARGIN, MARGIN + 100, MARGIN + 100 + rest);
    }

    @Test
    void stripesDoNotCoverTheLinesBetweenRows() {
        var fragments = layOut(p -> p.table(table -> {
            table.columns(c -> c.relative(1)).rowLines(1, Color.BLACK).stripes(Color.GRAY_200);
            for (int i = 0; i < 4; i++) table.body(b -> b.cell().text("row"));
        })).get(0).fragments();

        int firstLine = 0;
        while (!(fragments.get(firstLine) instanceof DrawLine)) firstLine++;
        assertThat(fragments.subList(firstLine, fragments.size())).hasSize(4).noneMatch(DrawRect.class::isInstance);
    }

    @Test
    void aCanvasThatDoesNotFitMovesToTheNextPage() {
        var pages = layOut(p -> {
            p.spacer(600);
            p.canvas(200, 300, c -> c.rect(0, 0, 200, 300, Color.BLACK));
        });

        assertThat(pages).hasPageCount(2);
        assertThat(all(pages.get(1), DrawCanvas.class)).singleElement().satisfies(canvas -> {
            assertThat(canvas.y()).isEqualTo(MARGIN);
            assertThat(canvas.scale()).isEqualTo(1f);
        });
    }

    @Test
    void aCanvasWiderThanThePageShrinks() {
        var canvas = all(layOut(p -> p.canvas(2000, 100, c -> {})).get(0), DrawCanvas.class).get(0);

        assertThat(canvas.width()).isCloseTo(PageSizes.A4.widthPt() - 2 * MARGIN, within(0.1f));
        assertThat(canvas.scale()).isCloseTo(canvas.width() / 2000, within(0.001f));
    }
}
