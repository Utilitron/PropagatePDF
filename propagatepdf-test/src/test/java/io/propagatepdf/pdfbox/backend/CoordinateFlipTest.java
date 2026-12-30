package io.propagatepdf.pdfbox.backend;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("CoordinateFlip")
class CoordinateFlipTest {

    @Test
    @DisplayName("an element at the top of the page maps to near pageHeight in PDF space")
    void flipY_topOfPage_mapsToPageHeight() {
        // Layout: element at y=0 (top), height=50, page=842
        // Expected PDF y: 842 - 0 - 50 = 792 (just below the top margin)
        float pdfY = CoordinateFlip.flipY(0f, 50f, 842f);
        assertThat(pdfY).isEqualTo(792f);
    }

    @Test
    @DisplayName("an element at the bottom of the page maps to near 0 in PDF space")
    void flipY_bottomOfPage_mapsToNearZero() {
        // Layout: element at y=792 (near bottom), height=50, page=842
        // Expected PDF y: 842 - 792 - 50 = 0
        float pdfY = CoordinateFlip.flipY(792f, 50f, 842f);
        assertThat(pdfY).isEqualTo(0f);
    }

    @Test
    @DisplayName("element in the middle of the page maps to the correct PDF y")
    void flipY_middleOfPage() {
        // Layout: element at y=371, height=100, page=842
        // Expected PDF y: 842 - 371 - 100 = 371
        float pdfY = CoordinateFlip.flipY(371f, 100f, 842f);
        assertThat(pdfY).isEqualTo(371f);
    }

    @Test
    @DisplayName("zero-height element: flipY equals flipPoint")
    void flipY_zeroHeight_equalsFlipPoint() {
        float layoutY = 200f;
        float pageH   = 842f;

        float viaFlipY     = CoordinateFlip.flipY(layoutY, 0f, pageH);
        float viaFlipPoint = CoordinateFlip.flipPoint(layoutY, pageH);

        assertThat(viaFlipY).isEqualTo(viaFlipPoint);
    }

    @Test
    @DisplayName("flipPoint at top of page returns pageHeight")
    void flipPoint_topOfPage_returnsPageHeight() {
        assertThat(CoordinateFlip.flipPoint(0f, 842f)).isEqualTo(842f);
    }

    @Test
    @DisplayName("flipPoint at bottom of page returns zero")
    void flipPoint_bottomOfPage_returnsZero() {
        assertThat(CoordinateFlip.flipPoint(842f, 842f)).isEqualTo(0f);
    }

    @Test
    @DisplayName("flipPoint at midpoint returns midpoint for a symmetric page")
    void flipPoint_midpoint_returnsPageMidpoint() {
        // y=421, pageH=842 → 842-421 = 421
        assertThat(CoordinateFlip.flipPoint(421f, 842f)).isEqualTo(421f);
    }

    @Test
    @DisplayName("applying flipPoint twice returns the original value")
    void flipPoint_appliedTwice_isIdentity() {
        float original = 300f;
        float pageH    = 842f;
        float result   = CoordinateFlip.flipPoint(CoordinateFlip.flipPoint(original, pageH), pageH);
        assertThat(result).isEqualTo(original);
    }

    @Test
    @DisplayName("flipY works correctly for Letter-size pages (792pt tall)")
    void flipY_letterPage() {
        // Layout: element at y=36 (top margin), height=14 (one line), page=792
        // Expected PDF y: 792 - 36 - 14 = 742
        float pdfY = CoordinateFlip.flipY(36f, 14f, 792f);
        assertThat(pdfY).isEqualTo(742f);
    }
}
