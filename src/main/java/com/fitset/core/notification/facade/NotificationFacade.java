package com.fitset.core.notification.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.service.NotificationService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class NotificationFacade {

    private final NotificationService notificationService;
    private final FeedService feedService;
    private final CommentService commentService;
    private final ProfileService profileService;
    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, PageQuery pageQuery) {
        Slice<Notification> notifications = notificationService.getNotificationPage(loginUserId, pageQuery);
        List<FeedSummary> feedSummaries = readFeedSummaries(feedIdsOf(notifications));
        List<UserProfile> actors = profileService.getProfilesByUserIds(actorIdsOf(notifications));
        List<FeedComment> comments = commentService.getCommentsByIds(commentIdsOf(notifications));

        return NotificationListResponse.of(notifications, actors, feedSummaries, comments);
    }

    public UnreadNotificationCountResponse getUnreadNotificationCount(UUID loginUserId) {
        return notificationService.getUnreadNotificationCount(loginUserId);
    }

    public void readNotification(UUID loginUserId, UUID notificationId) {
        notificationService.readNotification(loginUserId, notificationId);
    }

    public void readAllNotifications(UUID loginUserId) {
        notificationService.readAllNotifications(loginUserId);
    }

    private List<FeedSummary> readFeedSummaries(List<UUID> feedIds) {
        if (feedIds.isEmpty()) {
            return List.of();
        }
        List<Feed> feeds = feedService.getFeedsByIds(feedIds);
        List<Workout> workouts = workoutService.getWorkoutsByIds(workoutIdsOf(feeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return FeedSummary.listOf(feeds, workouts, exerciseMuscles, muscles);
    }

    private static List<UUID> feedIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static List<UUID> actorIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream()
                .map(Notification::getActorId)
                .distinct()
                .toList();
    }

    private static List<UUID> commentIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream()
                .map(Notification::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private static Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
