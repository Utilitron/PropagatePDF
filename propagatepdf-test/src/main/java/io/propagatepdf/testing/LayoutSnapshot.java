package io.propagatepdf.testing;

import io.propagatepdf.api.style.Color;
import io.propagatepdf.model.element.TextSpan;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;
import org.assertj.core.api.Assertions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Writes laid out pages as text, one line for each drawing command, so that a test can compare a
 * layout with an earlier one:
 *
 * <pre>
 * PAGE 1 595.28x841.89
 * TEXT  x=36.00 y=36.00 w=523.28 h=15.40 "Hello, world!"
 * LINE  x1=36.00 y1=56.00 x2=559.28 y2=56.00 w=0.50
 * </pre>
 */
public final class LayoutSnapshot {

    private LayoutSnapshot() {}

    public static String of(List<ResolvedPage> pages) {
        return pages.stream().map(LayoutSnapshot::of).collect(Collectors.joining("\n"));
    }

    private static String of(ResolvedPage page) {
        var text = new StringBuilder("PAGE " + page.pageNumber() + " "
            + f(page.pageSize().widthPt()) + "x" + f(page.pageSize().heightPt()));
        for (var fragment : page.fragments()) text.append('\n').append(of(fragment));
        return text.toString();
    }

    /**
     * Fails if the pages differ from the snapshot in a file. If there is no such file, it is
     * written. Delete it to accept a changed layout.
     */
    public static void assertMatches(List<ResolvedPage> pages, Path file) throws IOException {
        String snapshot = of(pages);
        if (Files.exists(file)) {
            Assertions.assertThat(snapshot).as("layout in " + file).isEqualTo(Files.readString(file));
            return;
        }
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, snapshot);
    }

    public static String of(ResolvedFragment fragment) {
        return switch (fragment) {
            case ResolvedFragment.DrawText t ->
                "TEXT  " + box(t.x(), t.y(), t.width(), t.height()) + " " + quote(t.text());
            case ResolvedFragment.DrawSpans s ->
                "SPANS " + box(s.x(), s.y(), s.width(), s.height()) + " "
                    + s.spans().stream().map(TextSpan::text).map(LayoutSnapshot::quote)
                        .collect(Collectors.joining(" "));
            case ResolvedFragment.DrawRect r ->
                "RECT  " + box(r.x(), r.y(), r.width(), r.height())
                    + " fill=" + hex(r.fill()) + " stroke=" + hex(r.stroke());
            case ResolvedFragment.DrawLine l ->
                "LINE  x1=%s y1=%s x2=%s y2=%s w=%s".formatted(
                    f(l.x1()), f(l.y1()), f(l.x2()), f(l.y2()), f(l.width()));
            case ResolvedFragment.DrawPath p ->
                "PATH  " + p.points().stream().map(point -> f(point.x()) + "," + f(point.y()))
                        .collect(Collectors.joining(" "))
                    + (p.closed() ? " closed" : "") + " fill=" + hex(p.fill()) + " stroke=" + hex(p.stroke());
            case ResolvedFragment.DrawImage i ->
                "IMAGE " + box(i.x(), i.y(), i.width(), i.height()) + " key=" + i.image().key().substring(0, 8);
            case ResolvedFragment.DrawCanvas c ->
                "CANVAS " + box(c.x(), c.y(), c.width(), c.height()) + " scale=" + f(c.scale())
                    + c.drawing().stream().map(part -> "\n  " + of(part)).collect(Collectors.joining());
            case ResolvedFragment.PageBoundary b ->
                b.pageSize() == null ? "BREAK"
                    : "BREAK size=" + f(b.pageSize().widthPt()) + "x" + f(b.pageSize().heightPt());
        };
    }

    private static String box(float x, float y, float width, float height) {
        return "x=%s y=%s w=%s h=%s".formatted(f(x), f(y), f(width), f(height));
    }

    private static String f(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String quote(String text) {
        return '"' + text.replace("\"", "\\\"") + '"';
    }

    private static String hex(Color color) {
        return color == null ? "none" : "#%02x%02x%02x".formatted(
            Math.round(color.r() * 255), Math.round(color.g() * 255), Math.round(color.b() * 255));
    }
}
