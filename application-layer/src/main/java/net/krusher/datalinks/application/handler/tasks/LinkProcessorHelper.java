package net.krusher.datalinks.application.handler.tasks;

import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.Setter;
import net.krusher.datalinks.application.handler.common.SlugifyProvider;
import net.krusher.datalinks.domain.model.page.Page;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class LinkProcessorHelper {

    private static final Set<String> UNLINKABLE_TAGS = Set.of("a", "pre", "code");

    private final PageService pageService;

    @Setter
    @ConfigProperty(name = "application.url")
    String applicationUrl;

    @Inject
    public LinkProcessorHelper(PageService pageService) {
        this.pageService = pageService;
    }

    /** Adds links to the other pages in {@code targets} to the page with this title. */
    @Transactional
    public void processLinkerForTitle(String title, List<String> targets) {
        String slug = SlugifyProvider.SLUGIFY.slugify(title);
        pageService.findBySlug(slug).ifPresent(page -> processLinkersPage(page, targets.stream()
                .filter(target -> !SlugifyProvider.SLUGIFY.slugify(target).equals(slug))
                .toList()));
    }

    @Transactional
    public void processUnlinkerForTitle(String title, List<String> titles) {
        String slug = SlugifyProvider.SLUGIFY.slugify(title);
        pageService.findBySlug(slug).ifPresent(page -> processUnlinkersPage(page, titles));
    }

    @Transactional
    public void processLinkersPage(Page page, List<String> titles) {
        Document doc = Jsoup.parse(page.getContent());
        doc.outputSettings().prettyPrint(false);
        int links = doc.select("a").size();
        linkerProcessNodes(doc.body().childNodes(), titles);
        // Only save real changes: every save adds an entry to the page history.
        if (doc.select("a").size() != links) {
            page.setContent(doc.body().html());
            pageService.save(page, null, null);
        }
    }

    @Transactional
    public void processUnlinkersPage(Page page, List<String> titles) {
        Document doc = Jsoup.parse(page.getContent());
        doc.outputSettings().prettyPrint(false);
        Set<String> slugs = titles.stream().map(SlugifyProvider.SLUGIFY::slugify).collect(Collectors.toSet());
        String prefix = applicationUrl + "/page/";
        boolean changed = false;
        for (Element link : doc.select("a")) {
            String href = link.attr("href");
            if (href.startsWith(prefix) && !pointsToAPage(href.substring(prefix.length()), slugs)) {
                link.replaceWith(new TextNode(link.text()));
                changed = true;
            }
        }
        // Only save real changes: every save adds an entry to the page history.
        if (changed) {
            page.setContent(doc.body().html());
            pageService.save(page, null, null);
        }
    }

    public void linkerProcessNodes(List<Node> nodes, List<String> titles) {
        Pattern pattern = titlesPattern(titles);
        if (pattern != null) {
            linkNodes(nodes, titles, pattern);
        }
    }

    private void linkNodes(List<Node> nodes, List<String> titles, Pattern pattern) {
        // Copy: the list is a live view and nodes get replaced while iterating.
        for (Node node : List.copyOf(nodes)) {
            if (node instanceof TextNode textNode) {
                linkText(textNode, titles, pattern);
            } else if (!(node instanceof Element element && UNLINKABLE_TAGS.contains(element.tagName()))) {
                linkNodes(node.childNodes(), titles, pattern);
            }
        }
    }

    /** One alternation, in the order given (longest first), so a link is never matched inside another. */
    private Pattern titlesPattern(List<String> titles) {
        String alternatives = titles.stream()
                .filter(title -> title.length() >= 4)
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return alternatives.isEmpty() ? null
                : Pattern.compile("(?<![\\p{L}\\p{M}\\p{N}_])(?:" + alternatives + ")(?![\\p{L}\\p{M}\\p{N}_])",
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private void linkText(TextNode node, List<String> titles, Pattern pattern) {
        // getWholeText() is the decoded text: it must only ever go back in as text, not as markup.
        String text = node.getWholeText();
        Matcher matcher = pattern.matcher(text);
        int end = 0;
        while (matcher.find()) {
            String match = matcher.group();
            String title = titles.stream().filter(match::equalsIgnoreCase).findFirst().orElse(match);
            node.before(new TextNode(text.substring(end, matcher.start())));
            node.before(new Element("a").attr("href", applicationUrl + "/page/" + encode(title)).text(match));
            end = matcher.end();
        }
        if (end > 0) {
            node.before(new TextNode(text.substring(end)));
            node.remove();
        }
    }

    /**
     * The editor percent encodes titles in links, the linker writes them as they are. Pages are looked up
     * by slug, so compare slugs, as opening the link would.
     */
    private boolean pointsToAPage(String target, Set<String> slugs) {
        String decoded = decode(target);
        return Stream.of(target, decoded, decoded.split("[?#]", 2)[0])
                .map(SlugifyProvider.SLUGIFY::slugify)
                .anyMatch(slugs::contains);
    }

    /** Same result as the editor's encodeURIComponent for the characters that matter in a path. */
    private static String encode(String title) {
        return URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String decode(String value) {
        try {
            // URLDecoder is meant for forms, where "+" means space; in a path it is a plus.
            return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}
