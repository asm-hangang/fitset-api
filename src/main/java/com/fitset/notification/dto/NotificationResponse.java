package com.fitset.notification.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.domain.NotificationType;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.user.domain.UserProfile;
import com.fitset.workout.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        InnerActorResponse actor,
        UUID feedId,
        UUID workoutId,
        String feedTitle,
        UUID commentId,
        String commentContent,
        boolean read,
        Instant createdAt
) {

    public static List<NotificationResponse> ofAll(
            List<Notification> notifications,
            List<UserProfile> actors,
            List<Feed> feeds,
            List<Workout> workouts,
            List<ExerciseMuscle> exerciseMuscles,
            List<Muscle> muscles,
            List<FeedComment> comments
    ) {
        Map<UUID, UserProfile> actorByUserId = actors.stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Feed> feedById = feeds.stream()
                .collect(toMap(Feed::getId, identity()));
        Map<UUID, Workout> workoutById = workouts.stream()
                .collect(toMap(Workout::getId, identity()));
        Map<UUID, FeedComment> commentById = comments.stream()
                .collect(toMap(FeedComment::getId, identity()));

        return notifications.stream()
                .map(notification -> new NotificationResponse(
                        notification.getId(),
                        notification.getType(),
                        InnerActorResponse.of(actorByUserId.get(notification.getActorId())),
                        notification.getFeedId(),
                        Optional.ofNullable(feedById.get(notification.getFeedId())).map(Feed::getWorkoutId).orElse(null),
                        Optional.ofNullable(feedById.get(notification.getFeedId()))
                                .map(feed -> workoutById.get(feed.getWorkoutId()).title(exerciseMuscles, muscles))
                                .orElse(null),
                        notification.getCommentId(),
                        Optional.ofNullable(commentById.get(notification.getCommentId()))
                                .map(FeedComment::getContent)
                                .orElse(null),
                        notification.isRead(),
                        notification.getCreatedAt()))
                .toList();
    }

    public record InnerActorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static InnerActorResponse of(UserProfile profile) {
            return new InnerActorResponse(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
        }
    }
}
