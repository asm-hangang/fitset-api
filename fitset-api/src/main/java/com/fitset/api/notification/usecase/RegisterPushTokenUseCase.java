package com.fitset.api.notification.usecase;

import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class RegisterPushTokenUseCase {

    private final PushTokenRepository pushTokenRepository;

    public record Input(
            UUID loginUserId,
            String token
    ) {

        PushToken toPushToken() {
            return new PushToken(loginUserId, token);
        }
    }

    public void execute(Input input) {
        pushTokenRepository.findByToken(input.token()).ifPresentOrElse(
                pushToken -> pushToken.assignTo(input.loginUserId()),
                () -> pushTokenRepository.save(input.toPushToken()));
    }
}
