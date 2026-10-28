package com.fitset.api.auth.login;

import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.domain.notification.PushTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final PushTokenRepository pushTokenRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        refreshTokenRepository.deleteByUserId(input.loginUserId());
        pushTokenRepository.deleteAllByUserId(input.loginUserId());
    }
}
