package com.fitset.core.notification.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.notification.repository.NotificationRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, PageQuery pageQuery) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, pageQuery.toPageRequest());
        List<FeedSummary> feedSummaries = readFeedSummaries(feedIdsOf(notifications));
        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIdsOf(notifications));
        List<FeedComment> comments = feedCommentRepository.findAllByIdIn(commentIdsOf(notifications));

        return NotificationListResponse.of(notifications, actors, feedSummaries, comments);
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

    @Transactional
    public void notifyCommentCreated(Feed feed, FeedComment comment) {
        Notification notification = Notification.comment(feed, comment);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyCommentLiked(FeedComment comment, UUID likerId) {
        Notification notification = Notification.commentLike(comment, likerId);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyFeedLiked(Feed feed, UUID likerId) {
        Notification notification = Notification.feedLike(feed, likerId);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyFollowed(Follow follow) {
        Notification notification = Notification.follow(follow);

        save(notification);
    }

    @Transactional
    public void deleteFeedNotifications(UUID feedId) {
        notificationRepository.deleteAllByFeedId(feedId);
    }

    @Transactional
    public void deleteCommentNotifications(UUID commentId) {
        notificationRepository.deleteAllByCommentId(commentId);
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        notificationRepository.deleteAllInvolvingUser(userId);
    }

    private void saveUnlessSelfAction(Notification notification) {
        if (!notification.isSelfAction()) {
            save(notification);
        }
    }

    private void save(Notification notification) {
        notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(notification));
    }

    private List<FeedSummary> readFeedSummaries(List<UUID> feedIds) {
        if (feedIds.isEmpty()) {
            return List.of();
        }

        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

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
