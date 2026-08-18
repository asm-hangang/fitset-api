package com.fitset.workout;

import com.fitset.exercise.Exercise;
import com.fitset.exercise.ExerciseReader;
import com.fitset.routine.RoutineValidator;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutReader workoutReader;
    private final WorkoutWriter workoutWriter;
    private final ExerciseReader exerciseReader;
    private final RoutineValidator routineValidator;

    public List<WorkoutSummaryResponse> getWorkouts(UUID loginUserId) {
        return workoutReader.readAllOwnedBy(loginUserId).stream()
                .map(WorkoutSummaryResponse::from)
                .toList();
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        return WorkoutDetailResponse.from(workout, exerciseReader.readAllByIds(workout.exerciseIds()));
    }

    @Transactional
    public WorkoutDetailResponse createWorkout(UUID loginUserId, @Valid WorkoutCommitRequest request) {
        routineValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        Workout workout = Workout.create(loginUserId, request);
        workoutWriter.append(workout);

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, @Valid WorkoutCommitRequest request) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);
        routineValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        workout.replaceSnapshot(request);
        workoutWriter.flush();

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutWriter.remove(workout);
    }
}
