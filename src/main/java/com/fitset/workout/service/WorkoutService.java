package com.fitset.workout.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.routine.implement.RoutineValidator;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerSetRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.implement.WorkoutReader;
import com.fitset.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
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

        Workout workout = newWorkout(loginUserId, request);
        workoutRepository.save(workout);

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);
        routineValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        replaceSnapshot(workout, request);
        workoutRepository.flush();

        return WorkoutDetailResponse.from(workout, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutRepository.delete(workout);
    }

    private Workout newWorkout(UUID userId, WorkoutCommitRequest request) {
        Workout workout = Workout.create(userId, request.routineId(), request.startedAt(), request.endedAt(),
                request.activeDurationSeconds());
        addExercises(workout, request);
        return workout;
    }

    private void replaceSnapshot(Workout workout, WorkoutCommitRequest request) {
        workout.replaceSnapshot(request.routineId(), request.startedAt(), request.endedAt(),
                request.activeDurationSeconds());
        addExercises(workout, request);
    }

    // 생략된 필드는 0 으로 채운다. 요청이 비워 둘 수 있다는 사실은 이 경계에서 끝난다.
    private void addExercises(Workout workout, WorkoutCommitRequest request) {
        for (InnerExerciseRequest exercise : request.exercises()) {
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            for (InnerSetRequest set : exercise.sets()) {
                added.addSet(
                        set.weight() == null ? BigDecimal.ZERO : set.weight(),
                        set.reps() == null ? 0 : set.reps(),
                        set.durationSeconds() == null ? 0 : set.durationSeconds(),
                        set.restSeconds() == null ? 0 : set.restSeconds());
            }
        }
    }
}
