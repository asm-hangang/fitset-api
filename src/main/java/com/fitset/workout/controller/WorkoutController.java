package com.fitset.workout.controller;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.common.page.PageSlice;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.service.ExerciseService;
import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCalendarDayResponse;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.CreateWorkoutResponse;
import com.fitset.workout.dto.ExerciseSetHistoryResponse;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.service.PersonalRecordService;
import com.fitset.workout.service.WorkoutService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WorkoutController implements WorkoutApi {

    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final PersonalRecordService personalRecordService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts", version = "1")
    public PaginationResponse<WorkoutSummaryResponse> getWorkouts(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) String yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        PageSlice<Workout> slice = workoutService.getWorkouts(loginUserId, yearMonth, page, limit);

        return PaginationResponse.of(slice.map(WorkoutSummaryResponse::of));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/calendar", version = "1")
    public ListApiResponse<WorkoutCalendarDayResponse> getWorkoutCalendar(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) String yearMonth
    ) {
        return ListApiResponse.of(workoutService.getWorkoutCalendar(loginUserId, yearMonth)
                .stream().map(WorkoutCalendarDayResponse::of).toList());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/exercises/{exerciseId}/sets", version = "1")
    public PaginationResponse<ExerciseSetHistoryResponse> getExerciseSetHistories(
            @LoginUser UUID loginUserId,
            @PathVariable UUID exerciseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        Exercise exercise = exerciseService.getExercise(exerciseId);
        PageSlice<ExerciseSetHistory> slice =
                workoutService.getExerciseSetHistories(loginUserId, exerciseId, page, limit);
        Set<UUID> personalRecordSetIds = personalRecordSetIds(loginUserId, exercise);

        return PaginationResponse.of(slice.map(history ->
                ExerciseSetHistoryResponse.of(history, personalRecordSetIds.contains(history.id()))));
    }

    private Set<UUID> personalRecordSetIds(UUID loginUserId, Exercise exercise) {
        return personalRecordService.getPersonalRecords(loginUserId, List.of(exercise)).stream()
                .map(PersonalRecord::setId)
                .collect(toUnmodifiableSet());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/{workoutId}", version = "1")
    public WorkoutDetailResponse getWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        Workout workout = workoutService.getWorkout(loginUserId, workoutId);
        List<Exercise> exercises = exerciseService.getExercises(workout.exerciseIds());

        return WorkoutDetailResponse.of(workout, exercises,
                personalRecordService.getPersonalRecords(loginUserId, exercises));
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(path = "/workouts", version = "1")
    public CreateWorkoutResponse createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        return CreateWorkoutResponse.of(workoutService.createWorkout(request.toNewWorkout(loginUserId)));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(path = "/workouts/{workoutId}", version = "1")
    public void updateWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        workoutService.updateWorkout(loginUserId, workoutId, request.toNewWorkout(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping(path = "/workouts/{workoutId}", version = "1")
    public void deleteWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        workoutService.deleteWorkout(loginUserId, workoutId);
    }
}
