package net.krusher.datalinks.application.common;

import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.domain.model.user.User;
import org.mindrot.jbcrypt.BCrypt;

public final class Passwords {

    private static final int MIN_LENGTH = 8;

    private Passwords() {
    }

    public static void set(User user, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
            throw new EngineException(ErrorType.BAD_REQUEST, "Password must be at least 8 characters long");
        }
        String salt = BCrypt.gensalt(12);
        user.setSalt(salt);
        user.setPassword(BCrypt.hashpw(rawPassword, salt));
    }
}
