package com.fitset.core.notification.service;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.service.ProfileService;
import com.fitset.core.user.service.UserPreferenceService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PushNotificationService {

    private final PushService pushService;
    private final UserPreferenceService userPreferenceService;
    private final ProfileService profileService;
    private final FeedService feedService;
    private final CommentService commentService;

    public void sendPushNotification(Notification notification) {
        UserSetting setting = userPreferenceService.getUserSettingOrDefault(notification.getRecipientId());
        if (!notification.getType().isAllowedBy(setting)) {
            return;
        }

        List<String> tokens = pushService.getTokens(notification.getRecipientId());
        if (tokens.isEmpty()) {
            return;
        }

        @Nullable PushMessage message = buildPushMessage(notification);
        if (message == null) {
            return;
        }

        List<String> invalidTokens = pushService.send(tokens, message);
        if (!invalidTokens.isEmpty()) {
            pushService.deleteTokens(invalidTokens);
        }
    }

    private @Nullable PushMessage buildPushMessage(Notification notification) {
        @Nullable UserProfile actor = profileService.findByUserId(notification.getActorId());
        if (actor == null) {
            return null;
        }

        @Nullable UUID commentId = notification.getCommentId();
        @Nullable FeedComment comment = commentId == null ? null : commentService.findById(commentId);
        @Nullable UUID feedId = notification.getFeedId();
        @Nullable Feed feed = feedId == null ? null : feedService.findById(feedId);

        return PushMessage.createIfPresent(notification, actor, feed, comment);
    }
}
