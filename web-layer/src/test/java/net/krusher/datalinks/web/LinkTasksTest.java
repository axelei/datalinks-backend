package net.krusher.datalinks.web;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import net.krusher.datalinks.domain.model.page.Page;
import net.krusher.datalinks.domain.model.user.UserLevel;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import net.krusher.datalinks.web.tasks.LinkTasks;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class LinkTasksTest {

    @Inject
    PageService pageService;

    @Inject
    LinkTasks linkTasks;

    private void create(String slug, String title, String content, UserLevel readBlock) {
        QuarkusTransaction.requiringNew().run(() -> pageService.save(Page.builder()
                .slug(slug).title(title).content(content).readBlock(readBlock).categories(new HashSet<>()).build(), null, null));
    }

    private Page page(String slug) {
        return QuarkusTransaction.requiringNew().call(() -> pageService.findBySlug(slug).orElseThrow());
    }

    private int revisions(String slug) {
        return QuarkusTransaction.requiringNew().call(
                () -> pageService.findByPage(pageService.findBySlug(slug).orElseThrow(), 0, 100).size());
    }

    @Test
    void nightlyTasksLinkPagesOnceAndKeepTheLinks() {
        create("red-fox", "Red Fox", "<p>A Red Fox is not a Secret Lair.</p>", null);
        create("forest", "Forest", "<h2>Home</h2><p>The red fox lives in the forest.</p>", null);
        create("secret-lair", "Secret Lair", "<p>Near the Forest.</p>", UserLevel.ADMIN);

        linkTasks.linkerTask();
        linkTasks.unlinkerTask();
        linkTasks.linkerTask();

        assertEquals("<h2>Home</h2><p>The <a href=\"https://example.com/page/Red%20Fox\">red fox</a> lives in the forest.</p>",
                page("forest").getContent());
        // No link to itself, and none to a restricted page.
        assertEquals("<p>A Red Fox is not a Secret Lair.</p>", page("red-fox").getContent());
        assertEquals(UserLevel.ADMIN, page("secret-lair").getReadBlock());
        assertEquals("<p>Near the <a href=\"https://example.com/page/Forest\">Forest</a>.</p>", page("secret-lair").getContent());
        assertEquals(2, revisions("forest"));
        assertEquals(1, revisions("red-fox"));
    }
}
