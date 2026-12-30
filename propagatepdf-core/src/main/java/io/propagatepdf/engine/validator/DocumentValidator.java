package io.propagatepdf.engine.validator;

import io.propagatepdf.engine.layout.EngineConfig;
import io.propagatepdf.engine.layout.LayoutException;
import io.propagatepdf.model.element.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks for problems that the elements can't see by themselves, such as a table row whose cells
 * don't match the table's columns. In strict mode they stop the layout, otherwise they are logged.
 */
public final class DocumentValidator {

    private static final System.Logger LOG = System.getLogger(DocumentValidator.class.getName());

    private final EngineConfig config;

    public DocumentValidator(EngineConfig config) {
        this.config = config;
    }

    /**
     * @throws LayoutException if strict validation is on and a problem is found
     */
    public void validate(DocumentElement document) {
        var problems = new ArrayList<String>();
        for (int i = 0; i < document.pages().size(); i++) {
            validatePage(document.pages().get(i), "page[" + i + "]", problems);
        }
        if (problems.isEmpty()) return;

        if (config.strictValidation()) {
            throw new LayoutException("Document validation failed with " + problems.size()
                + " problem(s):\n  - " + String.join("\n  - ", problems));
        }
        problems.forEach(problem -> LOG.log(System.Logger.Level.WARNING, problem));
    }

    private static void validatePage(PageElement page, String path, List<String> problems) {
        validateElement(page.body(), path + ".body", problems);
        if (page.header() != null) validateElement(page.header(), path + ".header", problems);
        if (page.footer() != null) validateElement(page.footer(), path + ".footer", problems);
    }

    private static void validateElement(LayoutElement element, String path, List<String> problems) {
        switch (element) {
            case DocumentElement ignored ->
                problems.add(path + ": a document can't be inside another element");
            case PageElement ignored ->
                problems.add(path + ": a page can't be inside another element");
            case ColumnElement column -> {
                for (int i = 0; i < column.children().size(); i++)
                    validateElement(column.children().get(i), path + ".children[" + i + "]", problems);
            }
            case RowElement row -> {
                for (int i = 0; i < row.items().size(); i++)
                    validateElement(row.items().get(i).element(), path + ".items[" + i + "]", problems);
            }
            case TableElement table -> {
                validateRows(table.headerRows(), table.columns().size(), path + ".headerRows", problems);
                validateRows(table.bodyRows(), table.columns().size(), path + ".bodyRows", problems);
            }
            case KeepTogetherElement keeper ->
                validateElement(keeper.child(), path + ".child", problems);
            case HeaderFooterElement band ->
                validateElement(band.content(), path + ".content", problems);
            case TextElement ignored -> {}
            case ImageElement ignored -> {}
            case CanvasElement ignored -> {}
            case SpacerElement ignored -> {}
            case PageBreakElement ignored -> {}
        }
    }

    private static void validateRows(List<TableRow> rows, int columns, String path, List<String> problems) {
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            if (row.effectiveColumnCount() != columns) {
                problems.add(path + "[" + i + "]: effective column count is "
                    + row.effectiveColumnCount() + " but table has " + columns + " columns");
            }
            for (int j = 0; j < row.cells().size(); j++) {
                validateElement(row.cells().get(j).content(), path + "[" + i + "].cells[" + j + "]", problems);
            }
        }
    }
}
