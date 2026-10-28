package com.fitset.api.workout;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.api.workout.mapper.GetWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.comment.CommentLikeCount;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutExerciseSetRepository;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
            UUID workoutId
    ) {
    }

    public record Output(
            UUID id,
            @Nullable UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int pause,
            int activeDuration,
            @Nullable Integer calories,
            List<Exercise> exercises,
            @Nullable HeartRate heartRate,
            @Nullable Feed feed
    ) {

        public record Exercise(
                UUID id,
                UUID exerciseId,
                String exerciseName,
                ExerciseType exerciseType,
                int sortOrder,
                List<Set> sets
        ) {

            public record Set(
                    UUID id,
                    int sortOrder,
                    @Nullable BigDecimal weight,
                    @Nullable Integer reps,
                    @Nullable Integer duration,
                    int rest,
                    @Nullable BigDecimal oneRepMax,
                    boolean personalRecord
            ) {
            }
        }

        public record HeartRate(
                int averageBpm,
                @Nullable Integer maxBpm,
                List<Bar> bars,
                List<Integer> zoneSeconds
        ) {

            public record Bar(
                    int min,
                    int max
            ) {
            }
        }

        public record Feed(
                UUID id,
                Author author,
                String title,
                @Nullable String content,
                FeedVisibility visibility,
                boolean hideWeight,
                boolean hideHeartRate,
                List<Muscle> primaryMuscles,
                List<Muscle> secondaryMuscles,
                long likeCount,
                boolean likedByMe,
                List<Comment> comments,
                Instant createdAt
        ) {

            public record Author(
                    UUID userId,
                    String nickname,
                    String profileImageUrl
            ) {
            }

            public record Muscle(
                    UUID muscleId,
                    String name,
                    int activation
            ) {
            }

            public record Comment(
                    UUID id,
                    Author author,
                    String content,
                    long likeCount,
                    boolean likedByMe,
                    Instant createdAt
            ) {
            }
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(input.workoutId());
        Feed feed = feedRepository.findByWorkoutId(input.workoutId()).orElse(null);
        verifyReadable(workout, feed, input.loginUserId());

        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightAt(workout);
        WorkoutHeartRate heartRate = heartRateVisibleTo(input.workoutId(), feed, input.loginUserId());
        List<WorkoutExerciseSet> personalRecords = personalRecordsOf(workout.getUserId(), workout.exerciseIds());

        Output.Feed feedOutput = feedOf(feed, workout, input.loginUserId());

        boolean weightHidden = weightHiddenFrom(feed, input.loginUserId());
        boolean owner = workout.getUserId().equals(input.loginUserId());

        return GetWorkoutMapper.toOutput(
                workout,
                exercises,
                personalRecords,
                bodyWeight,
                heartRate,
                feedOutput,
                weightHidden,
                owner);
    }

    private void verifyReadable(Workout workout, @Nullable Feed feed, UUID loginUserId) {
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return;
        }
        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
    }

    private List<WorkoutExerciseSet> personalRecordsOf(UUID userId, Set<UUID> exerciseIds) {
        return exerciseIds.stream()
                .map(exerciseId -> workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                userId, exerciseId))
                .flatMap(Optional::stream)
                .toList();
    }

    private @Nullable BigDecimal bodyWeightAt(Workout workout) {
        return bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
    }

    private @Nullable WorkoutHeartRate heartRateVisibleTo(UUID workoutId, @Nullable Feed feed, UUID loginUserId) {
        if (feed != null && feed.isHeartRateHiddenFrom(loginUserId)) {
            return null;
        }

        return workoutHeartRateRepository.findByWorkoutId(workoutId).orElse(null);
    }

    private Output.@Nullable Feed feedOf(@Nullable Feed feed, Workout workout, UUID loginUserId) {
        if (feed == null) {
            return null;
        }
        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        Set<UUID> participantIds = participantIdsOf(feed, comments);
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = feedLikeRepository.countByFeedId(feed.getId());
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId);
        List<CommentLikeCount> commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId);

        return GetWorkoutMapper.toFeed(feed, workout, exerciseMuscles, muscles, comments, participants,
                likeCount, likedByMe, commentLikeCounts, likedCommentIds);
    }

    private Set<UUID> participantIdsOf(Feed feed, List<FeedComment> comments) {
        return Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
    }

    private boolean weightHiddenFrom(@Nullable Feed feed, UUID loginUserId) {
        return feed != null && feed.isWeightHiddenFrom(loginUserId);
    }
}
