package com.fitset.core.notification.service;

import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.notification.domain.PushToken;
import com.fitset.core.notification.dto.RegisterPushTokenRequest;
import com.fitset.core.notification.infra.FcmClient;
import com.fitset.core.notification.repository.PushTokenRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PushService {

    private final PushTokenRepository pushTokenRepository;
    private final FcmClient fcmClient;

    @Transactional
    public void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request) {
        pushTokenRepository
                .findByToken(request.token())
                .ifPresentOrElse(
                        pushToken -> pushToken.assignTo(loginUserId),
                        () -> pushTokenRepository.save(request.toPushToken(loginUserId)));
    }

    @Transactional(readOnly = true)
    public List<String> getTokens(UUID userId) {
        return tokenValuesOf(pushTokenRepository.findAllByUserId(userId));
    }

    public List<String> send(List<String> tokens, PushMessage message) {
        return fcmClient.send(tokens, message.title(), message.body(), message.data());
    }

    @Transactional
    public void deleteTokens(List<String> tokens) {
        pushTokenRepository.deleteAllByTokenIn(tokens);
    }

    @Transactional
    public void deletePushTokens(UUID userId) {
        pushTokenRepository.deleteAllByUserId(userId);
    }

    private static List<String> tokenValuesOf(List<PushToken> pushTokens) {
        return pushTokens.stream().map(PushToken::getToken).toList();
    }
}
