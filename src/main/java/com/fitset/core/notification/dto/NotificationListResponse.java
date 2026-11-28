package com.fitset.core.notification.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.NotificationType;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record NotificationListResponse(
        List<NotificationResponse> items,
        boolean hasNext
) {

    public record NotificationResponse(
            UUID id,
            NotificationType type,
            ActorResponse actor,
            @Nullable UUID feedId,
            @Nullable UUID workoutId,
            @Nullable String feedTitle,
            @Nullable UUID commentId,
            @Nullable String commentContent,
            boolean read,
            Instant createdAt
    ) {
    }

    public record ActorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static ActorResponse from(UserProfile profile) {
            return new ActorResponse(profile.getUserId(), profile.getNickname().getValue(), profile.getProfileImageUrl().getValue());
        }
    }

    public static NotificationListResponse of(
            Slice<Notification> notifications,
            List<UserProfile> actors,
            List<FeedSummary> feeds,
            List<FeedComment> comments
    ) {
        Map<UUID, UserProfile> actorByUserId = actors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, FeedSummary> feedById = feeds.stream().collect(toMap(FeedSummary::feedId, identity()));
        Map<UUID, FeedComment> commentById = comments.stream().collect(toMap(FeedComment::getId, identity()));

        return new NotificationListResponse(
                notifications.getContent().stream()
                        .map(notification -> toNotification(
                                notification,
                                requireNonNull(actorByUserId.get(notification.getActorId())),
                                feedById.get(notification.getFeedId()),
                                commentById.get(notification.getCommentId())))
                        .toList(),
                notifications.hasNext());
    }

    private static NotificationResponse toNotification(
            Notification notification,
            UserProfile actor,
            @Nullable FeedSummary feed,
            @Nullable FeedComment comment
    ) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                ActorResponse.from(actor),
                notification.getFeedId(),
                feed == null ? null : feed.workoutId(),
                feed == null ? null : feed.title(),
                notification.getCommentId(),
                Optional.ofNullable(comment).map(FeedComment::getContent).orElse(null),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
