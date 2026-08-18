package com.fitset.workout.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.routine.implement.RoutineValidator;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.implement.WorkoutReader;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutReader workoutReader;
    private final WorkoutRepository workoutRepository;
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
    public WorkoutDetailResponse createWorkout(UUID loginUserId, WorkoutCommitRequest request) {
        routineValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        Workout workout = Workout.create(loginUserId, request);
        workoutRepository.save(workout);

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);
        routineValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        workout.replaceSnapshot(request);
        workoutRepository.flush();

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutRepository.delete(workout);
    }
}
