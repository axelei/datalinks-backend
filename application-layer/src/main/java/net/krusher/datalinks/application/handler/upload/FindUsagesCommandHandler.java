package net.krusher.datalinks.application.handler.upload;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.upload.UploadService;
import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.domain.model.page.PageShort;
import net.krusher.datalinks.domain.model.upload.Upload;

import java.util.List;
import java.util.Optional;

import static net.krusher.datalinks.application.handler.common.SlugifyProvider.SLUGIFY;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class FindUsagesCommandHandler {

    private final UploadService uploadService;
    private final UserHelper userHelper;


    public List<PageShort> handler(String filename, UUID loginToken) {
        Optional<Upload> upload = uploadService.findBySlug(SLUGIFY.slugify(filename));
        if (upload.isEmpty()) {
            throw new EngineException(ErrorType.FILE_NOT_FOUND, "File not found");
        }
        if (!userHelper.userCanSeeFile(upload.get(), loginToken)) {
            throw new EngineException(ErrorType.PERMISSIONS_ERROR, "User can't see file");
        }
        return uploadService.findUsages(upload.get().getId(), userHelper.pageScope(loginToken));
    }
}
