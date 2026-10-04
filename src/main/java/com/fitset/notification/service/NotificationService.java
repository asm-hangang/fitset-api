package com.fitset.notification.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.dto.NotificationResponse;
import com.fitset.notification.dto.UnreadNotificationCountResponse;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.domain.Feed;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;

    public PaginationResponse<NotificationResponse> getNotifications(UUID loginUserId, int page, int limit) {
        Slice<Notification> found = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, PageQuery.of(page, limit).toPageRequest());
        List<Notification> notifications = found.getContent();
        List<Feed> feeds = feedRepository.findAllByIdIn(
                notifications.stream().map(Notification::getFeedId).filter(Objects::nonNull).distinct().toList());
        List<Workout> workouts = workoutRepository.findAllByIdIn(feeds.stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new PaginationResponse<>(
                NotificationResponse.ofAll(
                        notifications,
                        userProfileRepository.findAllByUserIdIn(
                                notifications.stream().map(Notification::getActorId).distinct().toList()),
                        feeds,
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleRepository.findAllByExerciseIdIn(exerciseIds),
                        feedCommentRepository.findAllByIdIn(
                                notifications.stream().map(Notification::getCommentId).filter(Objects::nonNull).distinct().toList())),
                found.hasNext());
    }

    public UnreadNotificationCountResponse getUnreadNotificationCount(UUID loginUserId) {
        return new UnreadNotificationCountResponse(notificationRepository.countByRecipientIdAndReadAtIsNull(loginUserId));
    }

    @Transactional
    public void updateNotification(UUID loginUserId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.NOTIFICATION_NOT_FOUND));
        notification.verifyRecipient(loginUserId);

        notification.read(Instant.now());
    }

    @Transactional
    public void updateNotifications(UUID loginUserId) {
        notificationRepository.readAllByRecipientId(loginUserId, Instant.now());
    }
}
