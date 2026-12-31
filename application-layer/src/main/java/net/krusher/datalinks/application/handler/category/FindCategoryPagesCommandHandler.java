package net.krusher.datalinks.application.handler.category;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.page.CategoryService;
import net.krusher.datalinks.application.handler.common.SearchPaginationCommand;
import net.krusher.datalinks.application.handler.common.SlugifyProvider;
import net.krusher.datalinks.domain.model.page.PageShort;

import java.util.List;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class FindCategoryPagesCommandHandler {

    private final CategoryService categoryService;
    private final UserHelper userHelper;


    public List<PageShort> handler(SearchPaginationCommand searchPaginationCommand, UUID loginToken) {
        searchPaginationCommand.validate();
        return categoryService.getPagesByCategorySlug(
                SlugifyProvider.SLUGIFY.slugify(searchPaginationCommand.getQuery()),
                searchPaginationCommand.getPage(),
                searchPaginationCommand.getPageSize(),
                userHelper.pageScope(loginToken));
    }


}
