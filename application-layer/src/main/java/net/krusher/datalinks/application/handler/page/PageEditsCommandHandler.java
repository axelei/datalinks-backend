package net.krusher.datalinks.application.handler.page;

import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import net.krusher.datalinks.application.handler.common.SearchPaginationCommand;
import net.krusher.datalinks.domain.model.page.Edit;
import net.krusher.datalinks.domain.model.page.Page;

import java.util.List;
import java.util.Optional;

import static net.krusher.datalinks.application.handler.common.SlugifyProvider.SLUGIFY;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class PageEditsCommandHandler {

    private final PageService pageService;
    private final UserHelper userHelper;


    public List<Edit> handler(SearchPaginationCommand query, UUID loginToken) {
        query.validate();
        Optional<Page> page = pageService.findBySlug(SLUGIFY.slugify(query.getQuery()));
        if (page.isEmpty()) {
            return List.of();
        }
        if (!userHelper.userCanRead(page.get(), loginToken)) {
            throw new EngineException(ErrorType.PERMISSIONS_ERROR, "User can't read this page");
        }
        return pageService.findByPage(page.get(), query.getPage(), query.getPageSize());
    }
}
