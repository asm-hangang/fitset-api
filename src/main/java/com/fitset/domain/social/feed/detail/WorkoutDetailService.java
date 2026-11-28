package com.fitset.domain.social.feed.detail;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.training.workout.Workout;
import com.fitset.domain.training.workout.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.WorkoutHeartRate;
import com.fitset.domain.training.workout.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkoutDetailService {

    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final BlockRepository blockRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional(readOnly = true)
    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return workoutDetailOf(workout, false, false, null, loginUserId);
        }

        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return workoutDetailOf(
                workout,
                feed.isWeightHiddenFrom(loginUserId),
                feed.isHeartRateHiddenFrom(loginUserId),
                feed.getId(),
                loginUserId);
    }

    private WorkoutDetailResponse workoutDetailOf(
            Workout workout,
            boolean weightHidden,
            boolean heartRateHidden,
            @Nullable UUID feedId,
            UUID loginUserId
    ) {
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());

        BigDecimal bodyWeight = bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);

        WorkoutHeartRate heartRate = heartRateHidden
                ? null
                : workoutHeartRateRepository.findByWorkoutId(workout.getId()).orElse(null);

        List<UUID> personalRecordIds = workoutExerciseSetRepository
                .findPersonalRecordIdsByUserIdAndExerciseIdIn(workout.getUserId(), workout.exerciseIds());

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeight,
                heartRate,
                feedId,
                weightHidden,
                loginUserId);
    }
}
