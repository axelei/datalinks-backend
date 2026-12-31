package net.krusher.datalinks.application.handler.user;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import net.krusher.datalinks.engineering.model.domain.user.LoginTokenService;

import java.util.UUID;

@ApplicationScoped
@AllArgsConstructor(onConstructor_ = @Inject)
public class LogoutCommandHandler {

    private final LoginTokenService loginTokenService;

    @Transactional
    public void handler(UUID loginToken) {
        if (loginToken != null) {
            loginTokenService.deleteById(loginToken);
        }
    }
}
