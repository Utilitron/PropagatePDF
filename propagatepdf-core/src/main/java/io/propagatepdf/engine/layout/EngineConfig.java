package io.propagatepdf.engine.layout;

/**
 * Settings of a {@link LayoutEngine}.
 *
 * @param strictValidation  when {@code true}, a problem in the document, such as a table row
 *                          with too many cells, throws a {@link LayoutException}; when
 *                          {@code false} it is logged and layout goes on
 * @param totalPagesKnownAfterResolve  when {@code true}, {@code {pageNumber}} and
 *                          {@code {totalPages}} in texts are replaced by the numbers
 */
public record EngineConfig(boolean strictValidation, boolean totalPagesKnownAfterResolve) {

    public static final EngineConfig DEFAULT = builder().build();

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private boolean strictValidation            = false;
        private boolean totalPagesKnownAfterResolve = true;

        public Builder strictValidation(boolean v)            { strictValidation            = v; return this; }
        public Builder totalPagesKnownAfterResolve(boolean v) { totalPagesKnownAfterResolve = v; return this; }

        public EngineConfig build() {
            return new EngineConfig(strictValidation, totalPagesKnownAfterResolve);
        }
    }
}
