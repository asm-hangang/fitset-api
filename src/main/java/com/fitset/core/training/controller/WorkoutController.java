package com.fitset.core.training.controller;

import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.service.WorkoutDetailService;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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

    private final WorkoutService workoutService;
    private final WorkoutDetailService workoutDetailService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts")
    public WorkoutListResponse getWorkouts(
            @LoginUser UUID loginUserId,
            @RequestParam @Nullable YearMonth yearMonth,
            @RequestParam @Nullable UUID routineId,
            @RequestParam @Nullable Instant updatedSince,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return workoutService.getWorkouts(loginUserId, yearMonth, routineId, updatedSince, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts/{workoutId}")
    public WorkoutDetailResponse getWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        return workoutDetailService.getWorkout(loginUserId, workoutId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v2/workouts/{workoutId}")
    public WorkoutDetailV2Response getWorkoutV2(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        return workoutDetailService.getWorkoutV2(loginUserId, workoutId);
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/workouts")
    public WorkoutDetailResponse createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        UUID workoutId = workoutService.createWorkout(loginUserId, request).workoutId();

        return workoutDetailService.getWorkout(loginUserId, workoutId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/workouts/{workoutId}")
    public void updateWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId,
            @Valid @RequestBody UpdateWorkoutRequest request
    ) {
        workoutService.updateWorkout(loginUserId, workoutId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/workouts/{workoutId}")
    public void deleteWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        workoutService.deleteWorkout(loginUserId, workoutId);
    }
}
