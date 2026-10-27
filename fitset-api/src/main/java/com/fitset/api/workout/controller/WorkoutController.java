package com.fitset.api.workout.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.workout.controller.dto.CreateWorkoutRequest;
import com.fitset.api.workout.controller.dto.UpdateWorkoutRequest;
import com.fitset.api.workout.usecase.CreateWorkoutUseCase;
import com.fitset.api.workout.usecase.DeleteWorkoutUseCase;
import com.fitset.api.workout.usecase.GetWorkoutUseCase;
import com.fitset.api.workout.usecase.GetWorkoutsUseCase;
import com.fitset.api.workout.usecase.UpdateWorkoutUseCase;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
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
public class WorkoutController {

    private final GetWorkoutsUseCase getWorkoutsUseCase;
    private final GetWorkoutUseCase getWorkoutUseCase;
    private final CreateWorkoutUseCase createWorkoutUseCase;
    private final UpdateWorkoutUseCase updateWorkoutUseCase;
    private final DeleteWorkoutUseCase deleteWorkoutUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts")
    public GetWorkoutsUseCase.Output getWorkouts(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) YearMonth yearMonth,
            @RequestParam(required = false) UUID routineId,
            @RequestParam(required = false) Instant updatedSince,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getWorkoutsUseCase.execute(
                new GetWorkoutsUseCase.Input(loginUserId, yearMonth, routineId, updatedSince, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts/{workoutId}")
    public GetWorkoutUseCase.Output getWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        return getWorkoutUseCase.execute(new GetWorkoutUseCase.Input(loginUserId, workoutId));
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/workouts")
    public GetWorkoutUseCase.Output createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        UUID workoutId = createWorkoutUseCase.execute(request.toInput(loginUserId)).workoutId();

        return getWorkoutUseCase.execute(new GetWorkoutUseCase.Input(loginUserId, workoutId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/workouts/{workoutId}")
    public void updateWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId,
            @Valid @RequestBody UpdateWorkoutRequest request
    ) {
        updateWorkoutUseCase.execute(request.toInput(loginUserId, workoutId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/workouts/{workoutId}")
    public void deleteWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        deleteWorkoutUseCase.execute(new DeleteWorkoutUseCase.Input(loginUserId, workoutId));
    }
}
