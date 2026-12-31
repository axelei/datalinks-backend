package net.krusher.datalinks.application.common;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/** Allowlist for page HTML: keeps what the editor produces and drops everything that can execute. */
public final class HtmlSanitizer {

    // Only used to resolve relative links while checking their protocol; they are stored unchanged.
    private static final String BASE_URI = "https://localhost/";

    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("figure", "figcaption", "hr", "s", "mark", "del", "ins")
            .addAttributes(":all", "class", "style", "dir", "lang", "title")
            .addAttributes("a", "target", "rel")
            .addAttributes("img", "srcset", "sizes")
            .addAttributes("ol", "reversed")
            .addProtocols("a", "href", "tel")
            .addProtocols("img", "src", "data")
            .preserveRelativeLinks(true);

    private HtmlSanitizer() {
    }

    public static String sanitize(String html) {
        if (html == null) {
            return "";
        }
        return Jsoup.clean(html, BASE_URI, SAFELIST, new Document.OutputSettings().prettyPrint(false));
    }
}
