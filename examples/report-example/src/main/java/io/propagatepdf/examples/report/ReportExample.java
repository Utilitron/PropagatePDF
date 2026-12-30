package io.propagatepdf.examples.report;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.builder.CanvasBuilder;
import io.propagatepdf.api.builder.ColumnBuilder;
import io.propagatepdf.api.builder.PageBuilder;
import io.propagatepdf.api.builder.TableBuilder;
import io.propagatepdf.api.style.Color;
import io.propagatepdf.api.style.TextStyle;
import io.propagatepdf.api.unit.PageSizes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Writes {@code target/report.pdf}: justified text with bold words, a bar chart, a table, and a
 * long table on sideways pages.
 */
public final class ReportExample {

    private static final Color BLUE = Color.fromHex("#2a6fbb");
    private static final Color LINE = Color.fromHex("#d5dbe1");

    private record Quarter(String name, float revenue) {}

    private static final List<Quarter> QUARTERS = List.of(
        new Quarter("Q3 2024", 36.9f), new Quarter("Q4 2024", 38.2f), new Quarter("Q1 2025", 37.4f),
        new Quarter("Q2 2025", 39.0f), new Quarter("Q3 2025", 42.1f));

    public static void main(String[] args) throws Exception {
        var file = Path.of("target", "report.pdf");
        Files.createDirectories(file.getParent());

        Pdf.document()
            .margin(54)
            .title("Results of the third quarter")
            .author("Finance")
            .addPage(page -> {
                headerAndFooter(page);
                page.text("Results of the third quarter").fontSize(24).bold();
                page.text("July to September 2025").fontSize(12).color(Color.GRAY_50);
                page.spacer(20);
                page.column(ReportExample::summary);
                page.keepTogether(chart -> {
                    heading(chart, "Revenue in millions of dollars");
                    chart.canvas(487, 180, ReportExample::drawRevenue);
                });
                page.spacer(20);
                page.column(column -> {
                    heading(column, "Figures");
                    column.table(ReportExample::figures);
                });
            })
            .addPage(page -> {
                page.pageSize(PageSizes.A4.landscape());
                headerAndFooter(page);
                page.column(column -> {
                    heading(column, "Orders");
                    column.table(ReportExample::orders);
                });
            })
            .buildPdf(file);

        System.out.println("Wrote " + file.toAbsolutePath());
    }

    private static void headerAndFooter(PageBuilder page) {
        page.header(header -> {
            header.row(row -> {
                row.item().text("Acme Corporation").fontSize(8);
                row.item().text("Confidential").fontSize(8).color(Color.GRAY_50).alignRight();
            });
            header.spacer(12);
        });
        page.footer(footer -> {
            footer.spacer(12);
            footer.text("Page {pageNumber} of {totalPages}").fontSize(8).color(Color.GRAY_50).alignRight();
        });
    }

    private static void heading(ColumnBuilder column, String text) {
        column.text(text).fontSize(14).bold().color(BLUE).marginBottom(6);
    }

    private static void summary(ColumnBuilder column) {
        heading(column, "Summary");
        column.text("Revenue grew by ")
            .span("14%").bold()
            .span(" compared to the same quarter last year and reached ")
            .span("$42.1 million").bold()
            .span(", more than the planned $39.5 million. The operating margin rose by 2.3 points to "
                + "18.7% because costs grew more slowly than sales. Winning a new customer cost 11% "
                + "less than in the second quarter.")
            .alignJustify();
        column.spacer(20);
    }

    private static void drawRevenue(CanvasBuilder canvas) {
        float left   = 30;
        float bottom = canvas.height() - 20;
        float perMillion = (bottom - 14) / 50;
        var   label  = TextStyle.CAPTION.withSize(8);

        for (int millions = 0; millions <= 50; millions += 10) {
            float y = bottom - millions * perMillion;
            canvas.line(left, y, canvas.width(), y, 0.5f, LINE);
            canvas.text(String.valueOf(millions), left - 6, y + 3, label.right());
        }
        float step = (canvas.width() - left) / QUARTERS.size();
        for (int i = 0; i < QUARTERS.size(); i++) {
            var   quarter = QUARTERS.get(i);
            float middle  = left + step * (i + 0.5f);
            float top     = bottom - quarter.revenue() * perMillion;
            canvas.rect(middle - 22, top, 44, bottom - top, BLUE);
            canvas.text(String.valueOf(quarter.revenue()), middle, top - 4, label.center());
            canvas.text(quarter.name(), middle, bottom + 13, label.center());
        }
    }

    private static void figures(TableBuilder table) {
        table.columns(columns -> columns.relative(3).relative(1).relative(1).relative(1))
            .cellPadding(4)
            .rowLines(0.5f, LINE);
        table.header(header -> {
            header.cell().text("");
            for (var quarter : List.of("Q3 2025", "Q2 2025", "Q3 2024")) {
                header.cell().text(quarter).bold().alignRight();
            }
        });
        figure(table, "Gross margin", "67.4%", "66.1%", "64.8%");
        figure(table, "Operating income, $ million", "7.9", "6.5", "6.0");
        figure(table, "Operating margin", "18.7%", "16.4%", "16.4%");
        figure(table, "Employees", "312", "289", "261");
    }

    private static void figure(TableBuilder table, String name, String... values) {
        table.body(body -> {
            body.cell().text(name);
            for (var value : values) body.cell().text(value).alignRight();
        });
    }

    private static void orders(TableBuilder table) {
        table.columns(columns -> columns.fixed(60).relative(2).relative(3).fixed(80))
            .cellPadding(3)
            .grid(0.5f, LINE);
        table.header(header -> {
            for (var name : List.of("Number", "Customer", "Product", "Amount")) {
                header.cell().background(BLUE).text(name).bold().color(Color.WHITE);
            }
        });
        table.body(body -> {
            for (int i = 1; i <= 60; i++) {
                body.cell().text(1000 + i);
                body.cell().text("Customer " + i);
                body.cell().text(i % 3 == 0 ? "Platform license and support" : "Platform license");
                body.cell().text("$" + (i % 7 + 1) * 1250).alignRight();
            }
        });
    }
}
