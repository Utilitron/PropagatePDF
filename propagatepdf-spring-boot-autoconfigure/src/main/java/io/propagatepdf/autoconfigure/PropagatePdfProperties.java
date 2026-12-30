package io.propagatepdf.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under {@code propagatepdf} in {@code application.properties}.
 *
 * @param strictValidation  Whether a mistake in a document, such as a table row with too many cells, stops it instead of being logged.
 * @param systemFonts       Whether characters that no other font has may come from the fonts installed on the computer.
 */
@ConfigurationProperties(prefix = "propagatepdf")
public record PropagatePdfProperties(
    @DefaultValue("false") boolean strictValidation,
    @DefaultValue("true")  boolean systemFonts
) {}
