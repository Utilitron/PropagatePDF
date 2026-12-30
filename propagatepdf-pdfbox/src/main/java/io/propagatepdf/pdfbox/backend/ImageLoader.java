package io.propagatepdf.pdfbox.backend;

import io.propagatepdf.api.Image;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Stores the images of one document in it, each of them once. */
final class ImageLoader {

    private final PDDocument document;
    private final Map<String, PDImageXObject> loaded = new HashMap<>();

    ImageLoader(PDDocument document) {
        this.document = document;
    }

    PDImageXObject load(Image image) throws IOException {
        var result = loaded.get(image.key());
        if (result == null) {
            result = store(image.bytes());
            loaded.put(image.key(), result);
        }
        return result;
    }

    private PDImageXObject store(byte[] bytes) throws IOException {
        boolean jpeg = (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
        if (jpeg) return JPEGFactory.createFromByteArray(document, bytes);
        return LosslessFactory.createFromImage(document, ImageIO.read(new ByteArrayInputStream(bytes)));
    }
}
