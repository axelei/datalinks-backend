package net.krusher.datalinks.web.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileValidatorTest {

    @TempDir
    Path dir;

    @Test
    void svgIsStrippedOfActiveContent() throws IOException {
        Path file = dir.resolve("a.svg");
        Files.writeString(file, "<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:x=\"http://www.w3.org/1999/xhtml\" onload=\"a()\">"
                + "<x:script>a()</x:script><script>a()</script><a href=\"javascript:a()\"><rect/></a>"
                + "<use href=\"https://evil.example/x.svg#a\"/><use href=\"#ok\"/><animateTransform/>"
                + "<path id=\"ok\" d=\"M0 0\"/></svg>");

        var result = FileValidator.validateImage(file, "svg");
        assertTrue(result.valid());
        String svg = new String(result.inputStream().readAllBytes());

        for (String dangerous : new String[]{"script", "onload", "javascript:", "evil.example", "animateTransform"}) {
            assertFalse(svg.contains(dangerous), dangerous + " in " + svg);
        }
        assertTrue(svg.contains("href=\"#ok\""));
        assertTrue(svg.contains("d=\"M0 0\""));
    }
}
