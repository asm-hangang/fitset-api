package com.fitset.core.notification.facade;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.notification.service.PushService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.service.OptionService;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PushFacade {

    private final PushService pushService;
    private final OptionService optionService;
    private final ProfileService profileService;
    private final FeedService feedService;
    private final CommentService commentService;

    public void sendPushNotification(Notification notification) {
        UserSetting setting = optionService.getUserSettingOrDefault(notification.getRecipientId());
        if (!notification.getType().isAllowedBy(setting)) {
            return;
        }

        List<String> tokens = pushService.getTokens(notification.getRecipientId());
        if (tokens.isEmpty()) {
            return;
        }

        PushMessage message = buildPushMessage(notification);
        List<String> invalidTokens = pushService.send(tokens, message);
        if (!invalidTokens.isEmpty()) {
            pushService.deleteTokens(invalidTokens);
        }
    }

    public void deletePushTokens(UUID userId) {
        pushService.deletePushTokens(userId);
    }

    private PushMessage buildPushMessage(Notification notification) {
        UserProfile actor = profileService.getByUserId(notification.getActorId());
        @Nullable FeedComment comment = findComment(notification.getCommentId());
        @Nullable Feed feed = findFeed(notification.getFeedId());
        @Nullable UUID workoutId = feed == null ? null : feed.getWorkoutId();
        @Nullable String title = feed == null ? null : feed.getTitle();

        return PushMessage.of(notification, actor, workoutId, title, comment);
    }

    private @Nullable FeedComment findComment(@Nullable UUID commentId) {
        return commentId == null ? null : commentService.findById(commentId);
    }

    private @Nullable Feed findFeed(@Nullable UUID feedId) {
        return feedId == null ? null : feedService.findById(feedId);
    }
}
