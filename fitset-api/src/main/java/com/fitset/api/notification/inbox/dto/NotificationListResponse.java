package com.fitset.api.notification.inbox.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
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
            return new ActorResponse(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
        }
    }

    public static NotificationListResponse of(
            Slice<Notification> notifications,
            List<UserProfile> actors,
            List<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<FeedComment> comments
    ) {
        Map<UUID, UserProfile> actorByUserId = actors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Feed> feedById = feeds.stream().collect(toMap(Feed::getId, identity()));
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, FeedComment> commentById = comments.stream().collect(toMap(FeedComment::getId, identity()));

        return new NotificationListResponse(
                notifications.getContent().stream()
                        .map(notification -> toNotification(
                                notification,
                                requireNonNull(actorByUserId.get(notification.getActorId())),
                                feedById.get(notification.getFeedId()),
                                workoutById,
                                exerciseMuscles,
                                muscles,
                                commentById.get(notification.getCommentId())))
                        .toList(),
                notifications.hasNext());
    }

    private static NotificationResponse toNotification(
            Notification notification,
            UserProfile actor,
            @Nullable Feed feed,
            Map<UUID, Workout> workoutById,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            @Nullable FeedComment comment
    ) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                ActorResponse.from(actor),
                notification.getFeedId(),
                feed == null ? null : feed.getWorkoutId(),
                feed == null ? null
                        : requireNonNull(workoutById.get(feed.getWorkoutId())).title(exerciseMuscles, muscles),
                notification.getCommentId(),
                Optional.ofNullable(comment).map(FeedComment::getContent).orElse(null),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
