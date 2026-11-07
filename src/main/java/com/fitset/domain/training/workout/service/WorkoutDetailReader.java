package com.fitset.domain.training.workout.service;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutExerciseSet;
import com.fitset.domain.training.workout.domain.WorkoutHeartRate;
import com.fitset.domain.training.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutDetailReader {

    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public WorkoutDetailResponse read(
            Workout workout,
            boolean weightHidden,
            boolean heartRateHidden,
            WorkoutDetailResponse.@Nullable FeedResponse feed,
            UUID viewerId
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

        List<WorkoutExerciseSet> personalRecords = workout.exerciseIds().stream()
                .map(exerciseId -> workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                workout.getUserId(), exerciseId))
                .flatMap(Optional::stream)
                .toList();

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecords,
                bodyWeight,
                heartRate,
                feed,
                weightHidden,
                viewerId);
    }
}
