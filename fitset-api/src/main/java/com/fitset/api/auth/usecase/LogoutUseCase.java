package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.AuthTokenService;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class LogoutUseCase {

    private final AuthTokenService authTokenService;
    private final PushTokenRepository pushTokenRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public void execute(Input input) {
        authTokenService.revoke(input.loginUserId());
        pushTokenRepository.deleteAllByUserId(input.loginUserId());
    }
}
