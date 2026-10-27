package com.fitset.api.notification.usecase.output;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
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
