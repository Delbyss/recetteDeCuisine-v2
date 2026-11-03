package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.img.ImageProperties;
import cdad.projet.recettecuisine.service.img.ImageSanitizer;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class ImageSanitizerTest {
    private final ImageSanitizer sanitizer = new ImageSanitizer(new ImageProperties(Path.of("unused"), DataSize.ofMegabytes(5), 4096, 12000000));

    static Stream<String> forbiddenFiles() {
        return Stream.of("<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>",
                "GIF89aBAD", "<script>alert(1)</script>", "RIFF....WEBP", "not an image", "");
    }

    @ParameterizedTest
    @MethodSource("forbiddenFiles")
    void mimeAndPngExtensionDoNotMakeAnInvalidFileAcceptable(String raw) {
        assertThrows(BadRequestException.class, () -> sanitizer.sanitize(new MockMultipartFile(
                "file", "photo.png", "image/png", raw.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void jpegAndPngAreReallyDecodedAndReencodedWithoutTrailingCode() throws Exception {
        for (TypeImage type : TypeImage.values()) {
            byte[] original = picture(type.getExtension(), 16, 12);
            byte[] code = "UNIQUE_PAYLOAD_<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII);
            byte[] polyglot = Arrays.copyOf(original, original.length + code.length);
            System.arraycopy(code, 0, polyglot, original.length, code.length);
            var clean = sanitizer.sanitize(new MockMultipartFile("file", "../../untrusted-name.txt", "text/plain", polyglot));
            assertEquals(type, clean.type());
            assertEquals(16, clean.width()); assertEquals(12, clean.height());
            assertFalse(new String(clean.bytes(), StandardCharsets.ISO_8859_1).contains("UNIQUE_PAYLOAD_"));
            assertNotNull(ImageIO.read(new ByteArrayInputStream(clean.bytes())));
        }
    }

    @Test
    void corruptMagicHeaderDoesNotPassRealDecoding() {
        assertThrows(BadRequestException.class, () -> sanitizer.sanitize(new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", new byte[]{(byte) 255, (byte) 216, (byte) 255, 0})));
    }

    @Test
    void limitsDimensionsPixelsAndActualBytesEvenIfDeclaredSizeIsFalse() throws Exception {
        var tiny = new ImageSanitizer(new ImageProperties(Path.of("unused"), DataSize.ofBytes(1024), 32, 100));
        assertThrows(BadRequestException.class, () -> tiny.sanitize(new MockMultipartFile("file", picture("png", 33, 1))));
        assertThrows(BadRequestException.class, () -> tiny.sanitize(new MockMultipartFile("file", picture("png", 11, 10))));
        var oversized = new MockMultipartFile("file", new byte[2048]) {
            @Override public long getSize() { return 1; }
        };
        var error = assertThrows(ResponseStatusException.class, () -> tiny.sanitize(oversized));
        assertEquals(413, error.getStatusCode().value());
    }

    public static byte[] picture(String format, int width, int height) throws Exception {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, format, output));
        return output.toByteArray();
    }
}
