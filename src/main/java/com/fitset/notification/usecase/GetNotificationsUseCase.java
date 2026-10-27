package com.fitset.notification.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.notification.usecase.output.NotificationOutput;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
            List<NotificationOutput> items,
            boolean hasNext
    ) {

        static Output of(
                Slice<Notification> notifications,
                List<UserProfile> actors,
                List<Feed> feeds,
                List<Workout> workouts,
                List<ExerciseMuscle> exerciseMuscles,
                List<MuscleCategory> muscles,
                List<FeedComment> comments
        ) {
            Map<UUID, UserProfile> actorByUserId = actors.stream().collect(toMap(UserProfile::getUserId, identity()));
            Map<UUID, Feed> feedById = feeds.stream().collect(toMap(Feed::getId, identity()));
            Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
            Map<UUID, FeedComment> commentById = comments.stream().collect(toMap(FeedComment::getId, identity()));

            return new Output(
                    notifications.getContent().stream()
                            .map(notification -> NotificationOutput.of(
                                    notification,
                                    actorByUserId.get(notification.getActorId()),
                                    feedById.get(notification.getFeedId()),
                                    workoutById,
                                    exerciseMuscles,
                                    muscles,
                                    commentById.get(notification.getCommentId())))
                            .toList(),
                    notifications.hasNext());
        }
    }

    public Output execute(Input input) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<Feed> feeds = feedRepository.findAllByIdIn(notifications.getContent().stream()
                .map(Notification::getFeedId).filter(Objects::nonNull).distinct().toList());
        List<Workout> workouts = workoutRepository.findAllByIdIn(feeds.stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return Output.of(
                notifications,
                userProfileRepository.findAllByUserIdIn(
                        notifications.getContent().stream().map(Notification::getActorId).distinct().toList()),
                feeds,
                workouts,
                exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds),
                feedCommentRepository.findAllByIdIn(notifications.getContent().stream()
                        .map(Notification::getCommentId).filter(Objects::nonNull).distinct().toList()));
    }
}
