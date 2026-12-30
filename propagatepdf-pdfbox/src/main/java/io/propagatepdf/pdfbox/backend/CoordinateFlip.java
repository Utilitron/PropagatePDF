package io.propagatepdf.pdfbox.backend;

/**
 * Converts layout positions, where y grows downwards from the top of the page, to PDF positions,
 * where y grows upwards from the bottom.
 */
final class CoordinateFlip {

    private CoordinateFlip() {}

    /** Returns the bottom edge in the PDF of a box with this top edge and height. */
    static float flipY(float layoutY, float height, float pageH) {
        return pageH - layoutY - height;
    }

    static float flipPoint(float layoutY, float pageH) {
        return pageH - layoutY;
    }
}
