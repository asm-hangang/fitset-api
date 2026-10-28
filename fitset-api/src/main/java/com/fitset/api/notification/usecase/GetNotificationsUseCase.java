package com.fitset.api.notification.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.notification.usecase.mapper.GetNotificationsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetNotificationsUseCase {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<Notification> items,
            boolean hasNext
    ) {

        public record Notification(
                UUID id,
                NotificationType type,
                Actor actor,
                UUID feedId,
                UUID workoutId,
                String feedTitle,
                UUID commentId,
                String commentContent,
                boolean read,
                Instant createdAt
        ) {

            public record Actor(
                    UUID userId,
                    String nickname,
                    String profileImageUrl
            ) {
            }
        }
    }

    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                input.loginUserId(), pageRequest);
        List<UUID> feedIds = notifications.getContent().stream()
                .map(Notification::getFeedId).filter(Objects::nonNull).distinct().toList();
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        List<UUID> actorIds = notifications.getContent().stream().map(Notification::getActorId).distinct().toList();
        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIds);
        List<UUID> commentIds = notifications.getContent().stream()
                .map(Notification::getCommentId).filter(Objects::nonNull).distinct().toList();
        List<FeedComment> comments = feedCommentRepository.findAllByIdIn(commentIds);

        return GetNotificationsMapper.toOutput(
                notifications,
                actors,
                feeds,
                workouts,
                exerciseMuscles,
                muscles,
                comments);
    }
}
