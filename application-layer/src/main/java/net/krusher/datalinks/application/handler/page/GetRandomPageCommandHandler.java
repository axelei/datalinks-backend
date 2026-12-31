package net.krusher.datalinks.application.handler.page;

import net.krusher.datalinks.domain.model.user.ReadScope;
import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import net.krusher.datalinks.domain.model.page.PageShort;

import java.util.Optional;

@ApplicationScoped
public class GetRandomPageCommandHandler {

    private final PageService pageService;

    private final UserHelper userHelper;

    @Inject
    public GetRandomPageCommandHandler(PageService pageService, UserHelper userHelper) {
        this.pageService = pageService;
        this.userHelper = userHelper;
    }

    public Optional<PageShort> handler(UUID loginToken) {
        ReadScope scope = userHelper.pageScope(loginToken);
        int count = pageService.count(scope);
        return pageService.allPages((int) (Math.random() * count), 1, scope).stream().findFirst();
    }
}
