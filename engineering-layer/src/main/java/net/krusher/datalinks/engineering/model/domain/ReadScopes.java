package net.krusher.datalinks.engineering.model.domain;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import net.krusher.datalinks.domain.model.user.ReadScope;
import net.krusher.datalinks.domain.model.user.UserLevel;

public final class ReadScopes {

    private ReadScopes() {
    }

    public static Predicate readable(CriteriaBuilder cb, Path<UserLevel> readBlock, ReadScope scope) {
        Predicate blocked = readBlock.in(scope.levels());
        return scope.includeUnblocked() ? cb.or(cb.isNull(readBlock), blocked) : blocked;
    }
}
