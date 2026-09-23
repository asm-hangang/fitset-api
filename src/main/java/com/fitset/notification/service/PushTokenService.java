package com.fitset.notification.service;

import com.fitset.notification.dto.RegisterPushTokenRequest;
import com.fitset.notification.repository.PushTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PushTokenService {

    private final PushTokenRepository pushTokenRepository;

    public void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request) {
        pushTokenRepository.findByToken(request.token()).ifPresentOrElse(
                pushToken -> pushToken.assignTo(loginUserId),
                () -> pushTokenRepository.save(request.toPushToken(loginUserId)));
    }
}
