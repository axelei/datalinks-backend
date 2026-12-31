package net.krusher.datalinks.engineering.model.domain.user;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.Root;
import net.krusher.datalinks.engineering.mapper.TokenMapper;
import net.krusher.datalinks.domain.model.user.LoginToken;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class LoginTokenService {

    private final EntityManager entityManager;
    private final TokenMapper tokenMapper;
    private final LoginTokenRepositoryBean loginTokenRepositoryBean;

    @Inject
    public LoginTokenService(EntityManager entityManager, TokenMapper tokenMapper, LoginTokenRepositoryBean loginTokenRepositoryBean) {
        this.entityManager = entityManager;
        this.tokenMapper = tokenMapper;
        this.loginTokenRepositoryBean = loginTokenRepositoryBean;
    }

    public void saveToken(LoginToken loginToken) {
        entityManager.merge(tokenMapper.toEntity(loginToken));
    }

    public Optional<LoginToken> getById(UUID token) {
        if (Objects.isNull(token)) {
            return Optional.empty();
        }
        return loginTokenRepositoryBean.findByIdOptional(token)
                .map(tokenMapper::toModel)
                .filter(loginToken -> loginToken.getCreationDate() == null
                        || loginToken.getCreationDate().isAfter(expiryLimit()));
    }

    private static Instant expiryLimit() {
        return Instant.now().minus(30, ChronoUnit.DAYS);
    }

    public void deleteById(UUID token) {
        loginTokenRepositoryBean.deleteById(token);
    }

    /** Ends the user's sessions, optionally keeping the one making the request. */
    public void deleteByUserId(UUID userId, UUID keep) {
        if (keep == null) {
            loginTokenRepositoryBean.delete("userId", userId);
        } else {
            loginTokenRepositoryBean.delete("userId = ?1 and loginToken <> ?2", userId, keep);
        }
    }

    public void deleteExpired() {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaDelete<LoginTokenEntity> delete = cb.createCriteriaDelete(LoginTokenEntity.class);
        Root<LoginTokenEntity> e = delete.from(LoginTokenEntity.class);
        delete.where(cb.lessThan(e.get("creationDate"), expiryLimit()));
        entityManager.createQuery(delete).executeUpdate();
    }


}
