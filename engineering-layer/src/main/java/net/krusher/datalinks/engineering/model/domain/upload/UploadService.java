package net.krusher.datalinks.engineering.model.domain.upload;

import net.krusher.datalinks.domain.model.user.ReadScope;
import static net.krusher.datalinks.engineering.model.domain.ReadScopes.readable;
import io.vavr.control.Try;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import lombok.Setter;
import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.domain.model.page.PageShort;
import net.krusher.datalinks.domain.model.upload.Upload;
import net.krusher.datalinks.engineering.mapper.PageMapper;
import net.krusher.datalinks.engineering.mapper.UploadMapper;
import net.krusher.datalinks.engineering.model.domain.page.PageRepositoryBean;
import net.krusher.datalinks.engineering.model.domain.search.SearchService;
import org.apache.commons.codec.binary.Hex;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class UploadService {

    @Setter
    @ConfigProperty(name = "application.upload.dir")
    String uploadDir;

    private final UploadMapper uploadMapper;
    private final UploadRepositoryBean uploadRepositoryBean;
    private final UploadUsageRepositoryBean uploadUsageRepositoryBean;
    private final PageRepositoryBean pageRepositoryBean;
    private final PageMapper pageMapper;
    private final EntityManager entityManager;
    private final SearchService searchService;

    @Inject
    public UploadService(UploadMapper uploadMapper,
                         UploadRepositoryBean uploadRepositoryBean,
                         UploadUsageRepositoryBean uploadUsageRepositoryBean,
                         PageRepositoryBean pageRepositoryBean,
                         EntityManager entityManager,
                         PageMapper pageMapper,
                         SearchService searchService) {
        this.uploadMapper = uploadMapper;
        this.uploadRepositoryBean = uploadRepositoryBean;
        this.uploadUsageRepositoryBean = uploadUsageRepositoryBean;
        this.pageRepositoryBean = pageRepositoryBean;
        this.entityManager = entityManager;
        this.pageMapper = pageMapper;
        this.searchService = searchService;
    }

    public void save(Upload upload) throws IOException {
        byte[] bytes = upload.getInputStream().readAllBytes();
        String md5 = Try.of(() -> MessageDigest.getInstance("MD5"))
                .map(digest -> Hex.encodeHexString(digest.digest(bytes)))
                .getOrElseThrow(e -> new EngineException(ErrorType.UPLOAD_ERROR, "MD5 algorithm not found", e));
        String uploadPath = getUploadPath(md5, upload.getSlug());
        if (findBySlug(upload.getSlug()).isPresent()) {
            throw new EngineException(ErrorType.UPLOAD_ERROR, "File already exists");
        }
        upload.setMd5(md5);
        Path path = Path.of(uploadDir + uploadPath);
        if (!path.getParent().toFile().exists() && !path.getParent().toFile().mkdirs()) {
            throw new EngineException(ErrorType.UPLOAD_ERROR, "Can't create directory");
        }
        Files.write(path, bytes);
        UploadEntity entity = uploadMapper.toEntity(upload);
        uploadRepositoryBean.persist(entity);
        searchService.indexUpload(entity);
    }

    public void update(Upload upload) {
        UploadEntity entity = uploadMapper.toEntity(upload);
        entity = entityManager.merge(entity);
        searchService.indexUpload(entity);
    }

    public Optional<Upload> findBySlug(String slug) {
        Optional<Upload> upload = uploadRepositoryBean.find("slug", slug)
                .firstResultOptional()
                .map(uploadMapper::toModel);
        if (upload.isPresent()) {
            String uploadPath = getUploadPath(upload.get().getMd5(), upload.get().getSlug());
            upload.get().setInputStream(Try.of(() -> Files.newInputStream(Path.of(uploadDir + uploadPath)))
                    .getOrElse(() -> null));
        }
        return upload;
    }

    private String getUploadPath(String md5, String filename) {
        return md5.charAt(0) + "/" + md5.charAt(0) + md5.charAt(1) + "/" + filename;
    }

    public List<Upload> newUploads(int page, int pageSize, ReadScope scope) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<UploadEntity> cq = cb.createQuery(UploadEntity.class);
        Root<UploadEntity> root = cq.from(UploadEntity.class);
        cq.where(readable(cb, root.get("readBlock"), scope));
        cq.orderBy(cb.desc(root.get("creationDate")));
        TypedQuery<UploadEntity> query = entityManager.createQuery(cq);
        return query
                .setFirstResult(page * pageSize)
                .setMaxResults(pageSize)
                .getResultList().stream().map(uploadMapper::toModel).toList();
    }

    public void delete(Upload upload) {
        deleteUsages(upload.getId());
        File file = new File(uploadDir + getUploadPath(upload.getMd5(), upload.getSlug()));
        if (file.exists()) {
            file.delete();
        }
        uploadRepositoryBean.deleteById(upload.getId());
    }

    public void deleteUsages(UUID pageId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaDelete<UploadUsageEntity> delete = cb.createCriteriaDelete(UploadUsageEntity.class);
        Root<UploadUsageEntity> e = delete.from(UploadUsageEntity.class);
        delete.where(cb.equal(e.get("pageId"), pageId));
        entityManager.createQuery(delete).executeUpdate();
    }

    public void saveUsage(UploadUsageEntity uploadUsageEntity) {
        entityManager.merge(uploadUsageEntity);
    }

    public List<PageShort> findUsages(UUID uploadId, ReadScope pageScope) {
        List<UploadUsageEntity> result = uploadUsageRepositoryBean.find("uploadId", uploadId).list();
        return result.stream()
                .map(uploadUsageEntity -> pageRepositoryBean.findByIdOptional(uploadUsageEntity.getPageId()).orElseThrow())
                .filter(page -> pageScope.allows(page.getReadBlock()))
                .map(pageMapper::toModelShort).toList();
    }
}
