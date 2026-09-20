package com.fitset.workout.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.ExerciseSetHistoryResponse;
import com.fitset.workout.dto.WorkoutCalendarDayResponse;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.service.WorkoutQueryService;
import com.fitset.workout.service.WorkoutService;
import jakarta.validation.Valid;
import java.time.YearMonth;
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

    private final WorkoutQueryService workoutQueryService;
    private final WorkoutService workoutService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts", version = "1")
    public PaginationResponse<WorkoutSummaryResponse> getWorkouts(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) YearMonth yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return workoutQueryService.getWorkouts(loginUserId, yearMonth, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/calendar", version = "1")
    public ListApiResponse<WorkoutCalendarDayResponse> getWorkoutCalendar(
            @LoginUser UUID loginUserId,
            @RequestParam YearMonth yearMonth
    ) {
        return ListApiResponse.of(workoutQueryService.getWorkoutCalendar(loginUserId, yearMonth));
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
        return workoutQueryService.getExerciseSetHistories(loginUserId, exerciseId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/{workoutId}", version = "1")
    public WorkoutDetailResponse getWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        return workoutQueryService.getWorkout(loginUserId, workoutId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(path = "/workouts", version = "1")
    public WorkoutDetailResponse createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        UUID workoutId = workoutService.createWorkout(loginUserId, request);

        return workoutQueryService.getWorkout(loginUserId, workoutId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(path = "/workouts/{workoutId}", version = "1")
    public void updateWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        workoutService.updateWorkout(loginUserId, workoutId, request);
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
