package net.krusher.datalinks.application.handler.page;

import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.page.PageService;
import net.krusher.datalinks.domain.model.page.Edit;

import java.util.Optional;
import java.util.UUID;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class GetEditCommandHandler {

    private final PageService pageService;
    private final UserHelper userHelper;


    public Optional<Edit> handler(UUID editId, UUID loginToken) {
        Optional<Edit> edit = pageService.findEditById(editId);
        if (edit.isPresent() && (edit.get().getPage() == null
                || !userHelper.userCanRead(edit.get().getPage(), loginToken))) {
            throw new EngineException(ErrorType.PERMISSIONS_ERROR, "User can't read this page");
        }
        return edit;
    }
}
