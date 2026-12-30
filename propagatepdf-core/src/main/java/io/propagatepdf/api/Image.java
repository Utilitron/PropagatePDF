package io.propagatepdf.api;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * A picture for a document: PNG, JPEG, GIF, BMP or TIFF. An image used several times, such as
 * a logo in a header, is stored in the PDF once.
 */
public final class Image {

    /** Screens and most image files assume 96 pixels to the inch, a PDF has 72 points. */
    private static final float POINTS_PER_PIXEL = 72f / 96f;

    private final byte[] bytes;
    private final String key;
    private final int    widthPx;
    private final int    heightPx;

    private Image(byte[] bytes, int widthPx, int heightPx) {
        this.bytes    = bytes;
        this.key      = sha256(bytes);
        this.widthPx  = widthPx;
        this.heightPx = heightPx;
    }

    /**
     * @throws IllegalArgumentException if the data is not an image of a supported format
     */
    public static Image of(byte[] data) {
        byte[] bytes = data.clone();
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                    "Not a supported image. Use PNG, JPEG, GIF, BMP or TIFF.");
            }
            var reader = readers.next();
            try {
                reader.setInput(input);
                return new Image(bytes, reader.getWidth(0), reader.getHeight(0));
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("The image is damaged: " + e.getMessage(), e);
        }
    }

    /** Reads an image file. */
    public static Image of(Path file) {
        try {
            return of(Files.readAllBytes(file));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read image " + file, e);
        }
    }

    public byte[] bytes() { return bytes.clone(); }

    /** Identifies the content: equal images have equal keys. */
    public String key()   { return key; }

    public int widthPx()  { return widthPx; }
    public int heightPx() { return heightPx; }

    /** Width in points when shown at its own size. */
    public float widthPt()  { return widthPx * POINTS_PER_PIXEL; }

    /** Height in points when shown at its own size. */
    public float heightPt() { return heightPx * POINTS_PER_PIXEL; }

    @Override
    public boolean equals(Object other) {
        return other instanceof Image image && key.equals(image.key);
    }

    @Override
    public int hashCode() {
        return key.hashCode();
    }

    @Override
    public String toString() {
        return "Image[" + widthPx + "x" + heightPx + " px, " + key.substring(0, 8) + "]";
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
