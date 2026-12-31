package net.krusher.datalinks.application.handler.tasks;

import net.krusher.datalinks.domain.model.page.Page;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LinkProcessorHelperTest {

    private static Document link(String html, List<String> titles) {
        LinkProcessorHelper helper = new LinkProcessorHelper(Mockito.mock(PageService.class));
        helper.setApplicationUrl("https://example.com");
        Document doc = Jsoup.parse(html);
        helper.linkerProcessNodes(doc.body().childNodes(), titles);
        return doc;
    }

    private static String unlink(String html, List<String> titles) {
        PageService pageService = Mockito.mock(PageService.class);
        LinkProcessorHelper helper = new LinkProcessorHelper(pageService);
        helper.setApplicationUrl("https://example.com");
        Page page = Page.builder().content(html).build();
        helper.processUnlinkersPage(page, titles);
        Mockito.verify(pageService, Mockito.times(html.equals(page.getContent()) ? 0 : 1)).save(page, null, null);
        return page.getContent();
    }

    @Test
    void keepsLinksToExistingPagesHoweverTheyAreWritten() {
        String html = "<h2>T</h2><p><a href=\"https://example.com/page/Foo%20Bar\">encoded</a>"
                + "<a href=\"https://example.com/page/Canci%C3%B3n\">accent</a>"
                + "<a href=\"https://example.com/page/Foo Bar\">plain</a>"
                + "<a href=\"https://example.com/page/C%2B%2B%20tips\">plus</a>"
                + "<a href=\"https://example.com/page/100% sure\">percent</a>"
                + "<a href=\"https://example.com/page/foo%20bar#part\">fragment</a></p>";

        assertEquals(html, unlink(html, List.of("Foo Bar", "Canción", "C++ tips", "100% sure")));
    }

    @Test
    void removesLinksToMissingPages() {
        assertEquals("<p>gone and <a href=\"https://other.example/x\">external</a></p>",
                unlink("<p><a href=\"https://example.com/page/No%20Such\">gone</a> and <a href=\"https://other.example/x\">external</a></p>",
                        List.of("Foo Bar")));
    }

    @Test
    void linksWholeWordsWithEncodedAddresses() {
        Document doc = link("<p>Un café, dos cafés y C++ tips. CAFÉ!</p>", List.of("C++ tips", "Café"));

        assertEquals(List.of("https://example.com/page/Caf%C3%A9", "https://example.com/page/C%2B%2B%20tips",
                        "https://example.com/page/Caf%C3%A9"),
                doc.select("a").eachAttr("href"));
        assertEquals("Un café, dos cafés y C++ tips. CAFÉ!", doc.body().text());
    }

    @Test
    void leavesCodeAlone() {
        Document doc = link("<pre><code>Target</code></pre><p><code>Target</code></p>", List.of("Target"));

        assertEquals(0, doc.select("a").size());
    }

    @Test
    void escapedMarkupStaysText() {
        Document doc = link("<p>&lt;img src=x onerror=alert(1)&gt; Target</p>", List.of("Target"));

        assertEquals(0, doc.select("img").size());
        assertEquals("https://example.com/page/Target", doc.select("a").attr("href"));
    }

    @Test
    void quotesInTitlesCannotAddAttributes() {
        Document doc = link("<p>see x\" onclick=\"y now</p>", List.of("x\" onclick=\"y"));

        assertEquals(0, doc.select("[onclick]").size());
    }

    @Test
    void doesNotLinkInsideLinks() {
        Document doc = link("<p><a href=\"/a\"><strong>Target</strong></a></p>", List.of("Target"));

        assertEquals(1, doc.select("a").size());
    }
}
