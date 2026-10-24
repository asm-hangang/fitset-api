package com.fitset.workout.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.social.domain.CommentLikeCount;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.FeedMuscleResponse;
import com.fitset.social.dto.UserSummaryResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.WorkoutHeartRate;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.repository.WorkoutQueryDslRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;

    public record Input(
            UUID loginUserId,
            UUID workoutId
    ) {
    }

    public record Output(
            UUID id,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int pause,
            int activeDuration,
            Integer calories,
            List<ExerciseOutput> exercises,
            HeartRateOutput heartRate,
            FeedOutput feed
    ) {

        static Output of(
                Workout workout,
                List<Exercise> exercises,
                List<WorkoutExerciseSet> personalRecords,
                BigDecimal bodyWeight,
                WorkoutHeartRate heartRate,
                FeedOutput feed,
                boolean weightHidden,
                boolean owner
        ) {
            Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
            Set<UUID> personalRecordSetIds = personalRecords.stream()
                    .map(WorkoutExerciseSet::getId)
                    .collect(toUnmodifiableSet());

            return new Output(
                    workout.getId(),
                    workout.getRoutineId(),
                    workout.getStartedAt(),
                    workout.getEndedAt(),
                    workout.pause(),
                    workout.getActiveDuration(),
                    bodyWeight == null ? null : workout.calories(bodyWeight),
                    workout.getExercises().stream()
                            .map(exercise -> ExerciseOutput.of(
                                    exercise, exerciseById.get(exercise.getExerciseId()), personalRecordSetIds, weightHidden))
                            .toList(),
                    heartRate == null ? null : HeartRateOutput.of(heartRate, owner),
                    feed);
        }
    }

    public record ExerciseOutput(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<SetOutput> sets
    ) {

        static ExerciseOutput of(
                WorkoutExercise workoutExercise,
                Exercise exercise,
                Set<UUID> personalRecordSetIds,
                boolean weightHidden
        ) {
            return new ExerciseOutput(
                    workoutExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutExercise.getSortOrder(),
                    workoutExercise.getSets().stream()
                            .map(set -> SetOutput.of(set, personalRecordSetIds.contains(set.getId()), weightHidden))
                            .toList());
        }
    }

    public record SetOutput(
            UUID id,
            int sortOrder,
            BigDecimal weight,
            Integer reps,
            Integer duration,
            int rest,
            BigDecimal oneRepMax,
            boolean personalRecord
    ) {

        static SetOutput of(WorkoutExerciseSet set, boolean personalRecord, boolean weightHidden) {
            return new SetOutput(set.getId(), set.getSortOrder(), weightHidden ? null : set.getWeight(),
                    set.getReps(), set.getDuration(), set.getRest(), weightHidden ? null : set.getOneRepMax(),
                    personalRecord);
        }
    }

    public record HeartRateOutput(
            int averageBpm,
            Integer maxBpm,
            List<HeartRateBar> bars,
            List<Integer> zoneSeconds
    ) {

        static HeartRateOutput of(WorkoutHeartRate heartRate, boolean owner) {
            return new HeartRateOutput(heartRate.getAverageBpm(), owner ? heartRate.getMaxBpm() : null,
                    heartRate.getBars(), heartRate.getZoneSeconds());
        }
    }

    public record FeedOutput(
            UUID id,
            UserSummaryResponse author,
            String title,
            String content,
            FeedVisibility visibility,
            boolean hideWeight,
            boolean hideHeartRate,
            List<FeedMuscleResponse> primaryMuscles,
            List<FeedMuscleResponse> secondaryMuscles,
            long likeCount,
            boolean likedByMe,
            List<CommentOutput> comments,
            Instant createdAt
    ) {

        static FeedOutput of(
                Feed feed,
                Workout workout,
                List<ExerciseMuscle> exerciseMuscles,
                List<Muscle> muscles,
                List<FeedComment> comments,
                List<UserProfile> participants,
                long likeCount,
                boolean likedByMe,
                List<CommentLikeCount> commentLikeCounts,
                List<UUID> likedCommentIds
        ) {
            Map<UUID, UserProfile> profileByUserId = participants.stream()
                    .collect(toMap(UserProfile::getUserId, identity()));
            Map<UUID, Long> likeCountByCommentId = commentLikeCounts.stream()
                    .collect(toMap(CommentLikeCount::commentId, CommentLikeCount::count));
            Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);
            Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

            return new FeedOutput(
                    feed.getId(),
                    UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                    workout.title(exerciseMuscles, muscles),
                    feed.getContent(),
                    feed.getVisibility(),
                    feed.isHideWeight(),
                    feed.isHideHeartRate(),
                    FeedMuscleResponse.ofAll(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    FeedMuscleResponse.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    likeCount,
                    likedByMe,
                    comments.stream()
                            .map(comment -> new CommentOutput(
                                    comment.getId(),
                                    UserSummaryResponse.of(profileByUserId.get(comment.getUserId())),
                                    comment.getContent(),
                                    likeCountByCommentId.getOrDefault(comment.getId(), 0L),
                                    likedCommentIdSet.contains(comment.getId()),
                                    comment.getCreatedAt()))
                            .toList(),
                    feed.getCreatedAt());
        }
    }

    public record CommentOutput(
            UUID id,
            UserSummaryResponse author,
            String content,
            long likeCount,
            boolean likedByMe,
            Instant createdAt
    ) {
    }

    public Output execute(Input input) {
        Workout workout = workoutRepository.findByIdAndDeletedAtIsNull(input.workoutId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        Feed feed = feedRepository.findByWorkoutId(input.workoutId()).orElse(null);
        if (feed == null) {
            workout.verifyOwner(input.loginUserId());
        } else {
            feed.verifyVisibleTo(input.loginUserId(), blockRepository.existsBetween(input.loginUserId(), workout.getUserId()));
        }
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
        WorkoutHeartRate heartRate = feed != null && feed.isHeartRateHiddenFrom(input.loginUserId())
                ? null
                : workoutHeartRateRepository.findByWorkoutId(input.workoutId()).orElse(null);
        List<FeedComment> comments = feed == null
                ? List.of()
                : feedCommentRepository.findAllVisibleTo(feed.getId(), input.loginUserId());

        return Output.of(
                workout,
                exercises,
                workoutQueryDslRepository.findBestSets(workout.getUserId(), exercises),
                bodyWeight,
                heartRate,
                feed == null ? null : FeedOutput.of(
                        feed,
                        workout,
                        exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds()),
                        muscleRepository.findAllByExerciseIdIn(workout.exerciseIds()),
                        comments,
                        userProfileRepository.findAllByUserIdIn(
                                Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                                        .collect(toUnmodifiableSet())),
                        feedLikeRepository.countByFeedId(feed.getId()),
                        feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), input.loginUserId()),
                        feedCommentLikeRepository.countAllByFeedId(feed.getId()),
                        feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), input.loginUserId())),
                feed != null && feed.isWeightHiddenFrom(input.loginUserId()),
                workout.getUserId().equals(input.loginUserId()));
    }
}
