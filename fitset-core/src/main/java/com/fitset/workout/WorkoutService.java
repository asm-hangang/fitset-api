package com.fitset.workout;

import com.fitset.exercise.ExerciseReader;
import com.fitset.routine.RoutineReader;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutReader workoutReader;
    private final WorkoutWriter workoutWriter;
    private final ExerciseReader exerciseReader;
    private final RoutineReader routineReader;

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
    public WorkoutDetailResponse createWorkout(UUID loginUserId, WorkoutCommitRequest request) {
        routineReader.verifyExistsIfPresent(request.routineId());
        exerciseReader.verifyAllExist(request.exerciseIds());

        Workout workout = Workout.create(
                loginUserId,
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.exercises());
        workoutWriter.append(workout);

        return WorkoutDetailResponse.from(workout, exerciseReader.readAllByIds(request.exerciseIds()));
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);
        routineReader.verifyExistsIfPresent(request.routineId());
        exerciseReader.verifyAllExist(request.exerciseIds());

        workout.replaceSnapshot(
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.exercises());
        workoutWriter.flush();

        return WorkoutDetailResponse.from(workout, exerciseReader.readAllByIds(request.exerciseIds()));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutWriter.remove(workout);
    }
}
