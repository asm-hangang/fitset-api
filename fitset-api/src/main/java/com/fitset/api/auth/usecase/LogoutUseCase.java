package com.fitset.api.auth.usecase;

import com.fitset.core.domain.auth.repository.RefreshTokenRepository;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final PushTokenRepository pushTokenRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public void execute(Input input) {
        refreshTokenRepository.deleteByUserId(input.loginUserId());
        pushTokenRepository.deleteAllByUserId(input.loginUserId());
    }
}
