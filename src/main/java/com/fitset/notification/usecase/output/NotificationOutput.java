package com.fitset.notification.usecase.output;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleCategory;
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

public record NotificationOutput(
        UUID id,
        NotificationType type,
        ActorOutput actor,
        UUID feedId,
        UUID workoutId,
        String feedTitle,
        UUID commentId,
        String commentContent,
        boolean read,
        Instant createdAt
) {

    public static NotificationOutput of(
            Notification notification,
            UserProfile actor,
            Feed feed,
            Map<UUID, Workout> workoutById,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            FeedComment comment
    ) {
        return new NotificationOutput(
                notification.getId(),
                notification.getType(),
                ActorOutput.of(actor),
                notification.getFeedId(),
                feed == null ? null : feed.getWorkoutId(),
                feed == null ? null : workoutById.get(feed.getWorkoutId()).title(exerciseMuscles, muscles),
                notification.getCommentId(),
                Optional.ofNullable(comment).map(FeedComment::getContent).orElse(null),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
