package io.propagatepdf.autoconfigure;

import io.propagatepdf.api.RenderingBackend;
import io.propagatepdf.engine.layout.EngineConfig;
import io.propagatepdf.pdfbox.backend.PdfBoxBackend;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Provides a {@link RenderingBackend} that writes PDF files with PDFBox, unless the application
 * has its own. Pass it to {@link io.propagatepdf.api.Pdf#document(RenderingBackend)}.
 */
@AutoConfiguration
@ConditionalOnClass(PdfBoxBackend.class)
@EnableConfigurationProperties(PropagatePdfProperties.class)
public class PropagatePdfAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(RenderingBackend.class)
    PdfBoxBackend pdfBoxBackend(PropagatePdfProperties properties) {
        var backend = new PdfBoxBackend(EngineConfig.builder()
            .strictValidation(properties.strictValidation())
            .build());
        backend.fonts().useSystemFonts(properties.systemFonts());
        return backend;
    }
}
