package com.fitset.domain.notification;

import com.fitset.api.dto.RegisterPushTokenRequest;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedSummary;
import com.fitset.domain.social.feed.service.FeedSummaryReader;
import com.fitset.domain.user.option.UserSetting;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.infra.firebase.FcmClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class PushService {

    private final UserSettingRepository userSettingRepository;
    private final PushTokenRepository pushTokenRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedSummaryReader feedSummaryReader;
    private final FcmClient fcmClient;

    @Transactional
    public void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request) {
        pushTokenRepository.findByToken(request.token()).ifPresentOrElse(
                pushToken -> pushToken.assignTo(loginUserId),
                () -> pushTokenRepository.save(request.toPushToken(loginUserId)));
    }

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendPushNotification(NotificationCreatedEvent event) {
        Notification notification = event.notification();
        UserSetting setting = userSettingRepository.findByUserId(notification.getRecipientId())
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
        FeedSummary feed = Optional.ofNullable(notification.getFeedId())
                .flatMap(feedSummaryReader::find)
                .orElse(null);

        UUID workoutId = feed == null ? null : feed.workoutId();
        String title = feed == null ? null : feed.title();
        PushMessage message = PushMessage.of(notification, actor, workoutId, title, comment);

        List<String> invalidTokens = fcmClient.send(tokens, message.title(), message.body(), message.data());

        pushTokenRepository.deleteAllByTokenIn(invalidTokens);
    }
}
