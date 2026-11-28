package com.fitset.core.notification.service;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.notification.domain.PushToken;
import com.fitset.core.notification.dto.RegisterPushTokenRequest;
import com.fitset.core.notification.infra.FcmClient;
import com.fitset.core.notification.repository.PushTokenRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.service.FeedSummaryReader;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PushService {

    private final UserSettingRepository userSettingRepository;
    private final PushTokenRepository pushTokenRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedRepository feedRepository;
    private final FeedSummaryReader feedSummaryReader;
    private final FcmClient fcmClient;

    @Transactional
    public void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request) {
        pushTokenRepository
                .findByToken(request.token())
                .ifPresentOrElse(
                        pushToken -> pushToken.assignTo(loginUserId),
                        () -> pushTokenRepository.save(request.toPushToken(loginUserId)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendPushNotification(Notification notification) {
        UserSetting setting = userSettingRepository
                .findByUserId(notification.getRecipientId())
                .orElseGet(() -> UserSetting.defaultOf(notification.getRecipientId()));
        if (!notification.getType().isAllowedBy(setting)) {
            return;
        }

        List<String> tokens = pushTokenRepository.findAllByUserId(notification.getRecipientId()).stream()
                .map(PushToken::getToken)
                .toList();
        if (tokens.isEmpty()) {
            return;
        }

        UserProfile actor = userProfileRepository.getByUserId(notification.getActorId());
        FeedComment comment = Optional.ofNullable(notification.getCommentId())
                .flatMap(feedCommentRepository::findById)
                .orElse(null);
        Feed feed = Optional.ofNullable(notification.getFeedId())
                .flatMap(feedRepository::findById)
                .orElse(null);
        UUID workoutId = feed == null ? null : feed.getWorkoutId();
        String title = feed == null ? null : feedSummaryReader.read(feed).title();
        PushMessage message = PushMessage.of(notification, actor, workoutId, title, comment);

        List<String> invalidTokens = fcmClient.send(tokens, message.title(), message.body(), message.data());

        pushTokenRepository.deleteAllByTokenIn(invalidTokens);
    }

    @Transactional
    public void deletePushTokens(UUID userId) {
        pushTokenRepository.deleteAllByUserId(userId);
    }
}
