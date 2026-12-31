package net.krusher.datalinks.application.handler.upload;

import java.util.UUID;
import net.krusher.datalinks.application.common.UserHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import net.krusher.datalinks.engineering.model.domain.upload.UploadService;
import net.krusher.datalinks.application.handler.common.PaginationCommand;
import net.krusher.datalinks.domain.model.upload.Upload;

import java.util.List;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class NewUploadsCommandHandler {

    private final UploadService uploadService;
    private final UserHelper userHelper;


    public List<Upload> handler(PaginationCommand paginationCommand, UUID loginToken) {
        paginationCommand.validate();
        return uploadService.newUploads(paginationCommand.getPage(), paginationCommand.getPageSize(),
                userHelper.fileScope(loginToken));
    }

}
