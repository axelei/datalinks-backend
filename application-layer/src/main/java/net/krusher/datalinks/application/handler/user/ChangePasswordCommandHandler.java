package net.krusher.datalinks.application.handler.user;

import net.krusher.datalinks.application.common.Passwords;
import net.krusher.datalinks.engineering.model.domain.user.LoginTokenService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import net.krusher.datalinks.application.common.UserHelper;
import net.krusher.datalinks.engineering.model.domain.email.EmailService;
import net.krusher.datalinks.engineering.model.domain.email.PasswordChangeParams;
import net.krusher.datalinks.engineering.model.domain.user.UserService;
import net.krusher.datalinks.domain.exception.EngineException;
import net.krusher.datalinks.domain.exception.ErrorType;
import net.krusher.datalinks.domain.model.user.User;

import java.util.Map;
import java.util.Optional;

import lombok.AllArgsConstructor;
@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class ChangePasswordCommandHandler {

    private final UserHelper userHelper;
    private final UserService userService;
    private final EmailService emailService;
    private final LoginTokenService loginTokenService;


    @Transactional
    public void handler(ChangePasswordCommand changePasswordCommand) {
        Optional<User> user = userHelper.getUserFromLoginToken(changePasswordCommand.getLoginToken());
        if (user.isEmpty()) {
            throw new EngineException(ErrorType.USER_NOT_FOUND, "User not found");
        }
        Passwords.set(user.get(), changePasswordCommand.getPassword());
        userService.save(user.get());
        loginTokenService.deleteByUserId(user.get().getId(), changePasswordCommand.getLoginToken());
        emailService.sendPasswordChanged(user.get().getEmail(),
                Map.of(PasswordChangeParams.NAME, user.get().displayName()),
                user.get().getLanguage());
    }
}
