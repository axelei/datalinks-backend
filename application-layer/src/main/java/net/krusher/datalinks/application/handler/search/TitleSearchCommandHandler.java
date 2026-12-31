package net.krusher.datalinks.application.handler.search;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.search.SearchService;
import net.krusher.datalinks.domain.model.search.Foundling;

import java.util.List;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class TitleSearchCommandHandler {

    private final SearchService searchService;
    private final UserHelper userHelper;


    public List<Foundling> handler(String query, UUID loginToken) {
        return searchService.titleSearch(query, userHelper.pageScope(loginToken), userHelper.fileScope(loginToken));
    }
}
