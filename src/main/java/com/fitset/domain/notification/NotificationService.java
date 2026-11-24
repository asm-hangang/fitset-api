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
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedSummary;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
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
    private final UserProfileRepository userProfileRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedRepository feedRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, PageQuery pageQuery) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, pageQuery.toPageRequest());

        List<UUID> feedIds = notifications.getContent().stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<FeedSummary> feeds = feedSummariesOf(feedIds);

        List<UUID> actorIds = notifications.getContent().stream().map(Notification::getActorId).distinct().toList();
        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIds);

        List<UUID> commentIds = notifications.getContent().stream()
                .map(Notification::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<FeedComment> comments = feedCommentRepository.findAllByIdIn(commentIds);

        return NotificationListResponse.of(
                notifications,
                actors,
                feeds,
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

    private List<FeedSummary> feedSummariesOf(List<UUID> feedIds) {
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);

        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);

        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return FeedSummary.listOf(feeds, workouts, exerciseMuscles, muscles);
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
}
