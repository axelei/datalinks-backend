package net.krusher.datalinks.domain.model.user;

import io.quarkus.runtime.annotations.RegisterForReflection;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a user is allowed to read: resources with no explicit block (if the site default allows it)
 * plus resources blocked at a level the user reaches.
 */
@RegisterForReflection
public record ReadScope(boolean includeUnblocked, Set<UserLevel> levels) {

    public static ReadScope of(UserLevel userLevel, UserLevel defaultLevel) {
        return new ReadScope(
                defaultLevel.getLevel() <= userLevel.getLevel(),
                Arrays.stream(UserLevel.values())
                        .filter(level -> level.getLevel() <= userLevel.getLevel())
                        .collect(Collectors.toUnmodifiableSet()));
    }

    public boolean allows(UserLevel block) {
        return block == null ? includeUnblocked : levels.contains(block);
    }
}
