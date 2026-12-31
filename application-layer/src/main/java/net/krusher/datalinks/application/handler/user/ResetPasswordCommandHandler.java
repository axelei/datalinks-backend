package net.krusher.datalinks.application.handler.user;

import net.krusher.datalinks.application.common.Passwords;
import net.krusher.datalinks.engineering.model.domain.user.LoginTokenService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import net.krusher.datalinks.engineering.model.domain.email.EmailService;
import net.krusher.datalinks.engineering.model.domain.email.ResetParams;
import net.krusher.datalinks.engineering.model.domain.user.ResetTokenService;
import net.krusher.datalinks.engineering.model.domain.user.UserService;
import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.domain.model.user.ResetToken;
import net.krusher.datalinks.domain.model.user.User;
import org.apache.commons.lang3.RandomStringUtils;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class ResetPasswordCommandHandler {

    private final UserService userService;
    private final ResetTokenService resetTokenService;
    private final EmailService emailService;
    private final LoginTokenService loginTokenService;


    private static boolean isExpired(ResetToken token) {
        return token.getCreationDate() != null
                && token.getCreationDate().isBefore(Instant.now().minus(5, ChronoUnit.DAYS));
    }

    @Transactional
    public void handler(UUID resetTokenId) {
        Optional<ResetToken> resetToken = resetTokenService.getById(resetTokenId);
        if (resetToken.isEmpty() || isExpired(resetToken.get())) {
            throw new EngineException(ErrorType.RESET_REQUEST_NOT_FOUND, "User reset token not found");
        }
        User user = userService.getById(resetToken.get().getUserId()).orElseThrow();
        String newPassword = RandomStringUtils.secureStrong().nextAlphanumeric(12);
        Passwords.set(user, newPassword);

        userService.save(user);
        resetTokenService.deleteTokenById(resetTokenId);
        loginTokenService.deleteByUserId(user.getId(), null);

        emailService.sendResetMessage(user.getEmail(), Map.of(
                ResetParams.NAME, user.displayName(),
                ResetParams.NEW_PASSWORD, newPassword),
                user.getLanguage());

    }
}
