package net.krusher.datalinks.application.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HtmlSanitizerTest {

    @Test
    void keepsEditorMarkupUnchanged() {
        String html = "<h2 style=\"text-align:center;\">T</h2>"
                + "<figure class=\"image image-style-side image_resized\" style=\"width:50%;\">"
                + "<img src=\"https://example.com/file/get/a.png\" alt=\"a\" width=\"10\" height=\"10\"><figcaption>c</figcaption></figure>"
                + "<figure class=\"table\"><table><colgroup><col style=\"width:50%;\"></colgroup><tbody><tr><td colspan=\"2\">d</td></tr></tbody></table></figure>"
                + "<pre><code class=\"language-plaintext\">a\n  b &lt;script&gt;</code></pre>"
                + "<p><span style=\"color:hsl(0, 75%, 60%);\"><s>x</s></span> <a href=\"/page/Other\">o</a>&nbsp;</p><hr>";

        assertEquals(html, HtmlSanitizer.sanitize(html));
    }

    @Test
    void removesExecutableMarkup() {
        String result = HtmlSanitizer.sanitize("<p onclick=\"x()\">ok</p><script>x()</script><img src=\"x\" onerror=\"x()\">"
                + "<a href=\"javascript:x()\">j</a><iframe srcdoc=\"y\"></iframe><svg onload=\"x()\"></svg>");

        for (String dangerous : new String[]{"onclick", "onerror", "onload", "<script", "javascript:", "<iframe", "<svg"}) {
            assertFalse(result.contains(dangerous), dangerous + " in " + result);
        }
    }
}
