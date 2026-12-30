package io.propagatepdf.examples.invoice;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.builder.CanvasBuilder;
import io.propagatepdf.api.builder.ColumnBuilder;
import io.propagatepdf.api.builder.TableBuilder;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.model.geometry.Point;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Writes {@code target/invoice.pdf}: a header with a logo, a table that repeats its column names
 * on every page, and totals that stay together.
 */
public final class InvoiceExample {

    private static final Color ACCENT = Color.fromHex("#1f5f8b");
    private static final Color LINE   = Color.fromHex("#d5dbe1");
    private static final Color STRIPE = Color.fromHex("#f5f7f9");

    private record Item(String description, int quantity, BigDecimal price) {
        BigDecimal total() { return price.multiply(BigDecimal.valueOf(quantity)); }
    }

    private static final List<Item> ITEMS = List.of(
        new Item("Platform license, one year", 1, new BigDecimal("12000")),
        new Item("Engineering, first quarter", 40, new BigDecimal("185")),
        new Item("Engineering, second quarter", 38, new BigDecimal("185")),
        new Item("Security audit and penetration test", 1, new BigDecimal("4800")),
        new Item("Training workshop, two days", 2, new BigDecimal("1200")),
        new Item("Documentation and handover", 1, new BigDecimal("900")));

    public static void main(String[] args) throws Exception {
        var file = Path.of("target", "invoice.pdf");
        Files.createDirectories(file.getParent());

        Pdf.document()
            .title("Invoice 2025-0042")
            .author("Acme Corporation")
            .addPage(page -> {
                page.margin(48);
                page.header(header -> header.row(row -> {
                    row.item(1).column(logo -> logo.canvas(36, 36, InvoiceExample::drawLogo));
                    row.item(1).column(title -> {
                        title.text("Invoice 2025-0042").fontSize(16).bold().alignRight();
                        title.text("30 June 2025").color(Color.GRAY_50).alignRight();
                        title.spacer(16);
                    });
                }));
                page.footer(footer -> {
                    footer.rule(0.5f, LINE);
                    footer.spacer(6);
                    footer.text("Payment is due within 30 days. Page {pageNumber} of {totalPages}")
                        .fontSize(8).color(Color.GRAY_50);
                });

                page.row(row -> {
                    row.item().column(from -> address(from, "From", "Acme Corporation",
                        "123 Builder Lane, Suite 400", "San Francisco, CA 94107"));
                    row.item().column(to -> address(to, "To", "Beta Startup Inc.",
                        "456 Venture Avenue", "New York, NY 10001"));
                });
                page.spacer(24);
                page.table(InvoiceExample::items);
                page.spacer(16);
                page.keepTogether(InvoiceExample::totals);
            })
            .buildPdf(file);

        System.out.println("Wrote " + file.toAbsolutePath());
    }

    private static void drawLogo(CanvasBuilder canvas) {
        canvas.polygon(List.of(new Point(0, 36), new Point(18, 0), new Point(36, 36)), ACCENT);
        canvas.rect(12, 24, 12, 12, Color.WHITE);
    }

    private static void address(ColumnBuilder column, String label, String name, String... lines) {
        column.text(label).fontSize(8).color(Color.GRAY_50);
        column.text(name).bold();
        for (var line : lines) column.text(line);
    }

    private static void items(TableBuilder table) {
        table.columns(columns -> columns.relative(1).fixed(64).fixed(90).fixed(90))
            .cellPadding(5, 6)
            .rowLines(0.5f, LINE)
            .stripes(STRIPE);
        table.header(header -> {
            header.cell().background(ACCENT).text("Description").bold().color(Color.WHITE);
            for (var name : List.of("Quantity", "Price", "Total")) {
                header.cell().background(ACCENT).text(name).bold().color(Color.WHITE).alignRight();
            }
        });
        table.body(body -> {
            for (var item : ITEMS) {
                body.cell().text(item.description());
                body.cell().text(item.quantity()).alignRight();
                body.cell().text(money(item.price())).alignRight();
                body.cell().text(money(item.total())).alignRight();
            }
        });
    }

    private static void totals(ColumnBuilder column) {
        var subtotal = ITEMS.stream().map(Item::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        var tax      = subtotal.multiply(new BigDecimal("0.085")).setScale(2, RoundingMode.HALF_UP);
        column.row(row -> {
            row.item(3).empty();
            row.item(2).column(totals -> {
                total(totals, "Subtotal", subtotal, false);
                total(totals, "Tax, 8.5%", tax, false);
                totals.spacer(4);
                totals.rule(1, ACCENT);
                totals.spacer(4);
                total(totals, "Total due", subtotal.add(tax), true);
            });
        });
    }

    private static void total(ColumnBuilder column, String label, BigDecimal amount, boolean bold) {
        column.row(row -> {
            var name  = row.item().text(label);
            var value = row.item().text(money(amount)).alignRight();
            if (bold) {
                name.bold().fontSize(12);
                value.bold().fontSize(12);
            }
        });
    }

    private static String money(BigDecimal amount) {
        return String.format(Locale.US, "$%,.2f", amount);
    }
}
