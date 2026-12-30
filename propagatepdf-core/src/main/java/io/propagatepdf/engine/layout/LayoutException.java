package io.propagatepdf.engine.layout;

/** Thrown when a document can't be laid out. */
public class LayoutException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LayoutException(String message) {
        super(message);
    }
}
