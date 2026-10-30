package com.fitset.domain.notification;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.NotificationListResponse;
import com.fitset.api.dto.UnreadNotificationCountResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.Workout;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, int page, int limit) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, getPageRequest(page, limit));

        List<Feed> feeds = feedRepository.findAllByIdIn(referencedFeedIdsOf(notifications));
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIdsOf(notifications));
        List<FeedComment> comments = feedCommentRepository.findAllByIdIn(referencedCommentIdsOf(notifications));

        return NotificationListResponse.of(
                notifications,
                actors,
                feeds,
                workouts,
                exerciseMuscles,
                muscles,
                comments);
    }

    @Transactional(readOnly = true)
    public UnreadNotificationCountResponse getUnreadNotificationCount(UUID loginUserId) {
        long unreadCount = notificationRepository.countByRecipientIdAndReadAtIsNull(loginUserId);

        return new UnreadNotificationCountResponse(unreadCount);
    }

    @Transactional
    public void readNotification(UUID loginUserId, UUID notificationId) {
        Notification notification = notificationRepository.getById(notificationId);
        notification.verifyRecipient(loginUserId);

        notification.read(Instant.now());
    }

    @Transactional
    public void readAllNotifications(UUID loginUserId) {
        notificationRepository.readAllByRecipientId(loginUserId, Instant.now());
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> referencedFeedIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private List<UUID> actorIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream().map(Notification::getActorId).distinct().toList();
    }

    private List<UUID> referencedCommentIdsOf(Slice<Notification> notifications) {
        return notifications.getContent().stream()
                .map(Notification::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
