package io.propagatepdf.testing;

import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.Point;
import io.propagatepdf.model.geometry.ResolvedFragment.*;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class LayoutSnapshotTest {

    private static List<ResolvedPage> pages(String text) {
        return List.of(new ResolvedPage(PageSizes.A4, 1, List.of(
            new DrawText(36f, 36f, 523.28f, 15.4f, text, TextStyle.BODY))));
    }

    @Test
    void writesOneLineForEachFragment() {
        var page = new ResolvedPage(PageSizes.A4, 1, List.of(
            new DrawText(36f, 36f, 100f, 15.4f, "Say \"hello\"", TextStyle.BODY),
            new DrawSpans(0f, 0f, 10f, 5f, List.of(new TextSpan("a", TextStyle.BODY),
                new TextSpan("b", TextStyle.BODY)), TextStyle.Alignment.LEFT),
            new DrawRect(10f, 20f, 100f, 50f, Color.fromHex("#ff0000"), null, 0f, 0f),
            new DrawLine(36f, 56f, 559.28f, 56f, 0.5f, Color.BLACK),
            new DrawCanvas(1f, 2f, 3f, 4f, 1f, List.of(
                new DrawPath(List.of(new Point(0, 0), new Point(1, 1)), true, Color.WHITE, null, 0f)))));

        assertThat(LayoutSnapshot.of(List.of(page))).isEqualTo("""
            PAGE 1 595.28x841.89
            TEXT  x=36.00 y=36.00 w=100.00 h=15.40 "Say \\"hello\\""
            SPANS x=0.00 y=0.00 w=10.00 h=5.00 "a" "b"
            RECT  x=10.00 y=20.00 w=100.00 h=50.00 fill=#ff0000 stroke=none
            LINE  x1=36.00 y1=56.00 x2=559.28 y2=56.00 w=0.50
            CANVAS x=1.00 y=2.00 w=3.00 h=4.00 scale=1.00
              PATH  0.00,0.00 1.00,1.00 closed fill=#ffffff stroke=none""");
    }

    @Test
    void comparesWithTheFirstRun(@TempDir Path folder) throws Exception {
        var file = folder.resolve("snapshots/hello.txt");
        LayoutSnapshot.assertMatches(pages("Hello"), file);

        assertThatCode(() -> LayoutSnapshot.assertMatches(pages("Hello"), file)).doesNotThrowAnyException();
        assertThatExceptionOfType(AssertionError.class)
            .isThrownBy(() -> LayoutSnapshot.assertMatches(pages("Bye"), file))
            .withMessageContaining("Bye");
    }
}
