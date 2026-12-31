package net.krusher.datalinks.application.handler.search;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.search.SearchService;
import net.krusher.datalinks.application.handler.common.SearchPaginationCommand;
import net.krusher.datalinks.domain.model.search.Foundling;

import java.util.List;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class SearchCommandHandler {

    private final SearchService searchService;
    private final UserHelper userHelper;


    public List<Foundling> handler(SearchPaginationCommand query, UUID loginToken) {
        query.validate();
        return searchService.search(query.getQuery(), query.getPage(), query.getPageSize(),
                userHelper.pageScope(loginToken), userHelper.fileScope(loginToken));
    }
}
