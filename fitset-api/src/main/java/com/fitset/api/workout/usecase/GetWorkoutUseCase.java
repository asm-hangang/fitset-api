package com.fitset.api.workout.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.usecase.output.ExerciseOutput;
import com.fitset.api.workout.usecase.output.FeedOutput;
import com.fitset.api.workout.usecase.output.HeartRateOutput;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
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
    private final MuscleCategoryRepository muscleCategoryRepository;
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
                        muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds()),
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
