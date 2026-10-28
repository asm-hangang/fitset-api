package com.fitset.api.notification.inbox;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.notification.inbox.mapper.GetNotificationsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
                @Nullable UUID feedId,
                @Nullable UUID workoutId,
                @Nullable String feedTitle,
                @Nullable UUID commentId,
                @Nullable String commentContent,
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

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                input.loginUserId(), pageRequest);

        List<UUID> feedIds = referencedFeedIdsOf(notifications);
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);

        List<UUID> workoutIds = workoutIdsOf(feeds);
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UUID> actorIds = actorIdsOf(notifications);
        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIds);

        List<UUID> commentIds = referencedCommentIdsOf(notifications);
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
