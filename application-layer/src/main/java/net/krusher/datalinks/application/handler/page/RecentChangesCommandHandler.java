package net.krusher.datalinks.application.handler.page;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import net.krusher.datalinks.application.handler.common.PaginationCommand;
import net.krusher.datalinks.domain.model.page.Edit;

import java.util.List;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class RecentChangesCommandHandler {

    private final PageService pageService;
    private final UserHelper userHelper;


    public List<Edit> handler(PaginationCommand paginationCommand, UUID loginToken) {
        paginationCommand.validate();
        return pageService.editsSortBy("date", paginationCommand.getPage(), paginationCommand.getPageSize(),
                userHelper.pageScope(loginToken));
    }
}
