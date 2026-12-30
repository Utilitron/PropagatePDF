package io.propagatepdf.autoconfigure;

import io.propagatepdf.api.Pdf;
import io.propagatepdf.api.RenderingBackend;
import io.propagatepdf.engine.layout.LayoutException;
import io.propagatepdf.pdfbox.backend.PdfBoxBackend;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PropagatePdfAutoConfigurationTest {

    private final ApplicationContextRunner app = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(PropagatePdfAutoConfiguration.class));

    @Test
    void theBackendWritesDocuments() {
        app.run(context -> {
            byte[] pdf = Pdf.document(context.getBean(RenderingBackend.class))
                .addPage(page -> page.text("Hello"))
                .toBytes();
            assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        });
    }

    @Test
    void strictValidationCanBeTurnedOn() {
        app.withPropertyValues("propagatepdf.strict-validation=true").run(context -> {
            var document = Pdf.document(context.getBean(RenderingBackend.class))
                .addPage(page -> page.table(table -> table
                    .columns(columns -> columns.relative(1))
                    .header(header -> header.cell(2).text("Too wide"))));
            assertThatExceptionOfType(LayoutException.class).isThrownBy(document::toBytes);
        });
    }

    @Test
    void theApplicationsOwnBackendIsKept() {
        RenderingBackend own = (pages, out) -> {};
        app.withBean(RenderingBackend.class, () -> own).run(context ->
            assertThat(context.getBean(RenderingBackend.class)).isSameAs(own));
    }

    @Test
    void nothingIsSetUpWithoutPdfBox() {
        app.withClassLoader(new FilteredClassLoader(PdfBoxBackend.class)).run(context ->
            assertThat(context).hasNotFailed().doesNotHaveBean(RenderingBackend.class));
    }
}
