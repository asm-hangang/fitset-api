package com.fitset.core.training.legacy.controller;

import com.fitset.core.social.legacy.facade.LegacyWorkoutFeedFacade;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.facade.WorkoutFacade;
import com.fitset.core.training.legacy.dto.WorkoutDetailResponse;
import com.fitset.global.security.web.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LegacyWorkoutController {

    private final WorkoutFacade workoutFacade;
    private final LegacyWorkoutFeedFacade legacyWorkoutFeedFacade;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts/{workoutId}")
    public WorkoutDetailResponse getWorkout(@LoginUser UUID loginUserId, @PathVariable UUID workoutId) {
        return legacyWorkoutFeedFacade.withFeed(loginUserId, workoutFacade.getWorkoutDetail(loginUserId, workoutId));
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/workouts")
    public WorkoutDetailResponse createWorkout(
            @LoginUser UUID loginUserId, @Valid @RequestBody CreateWorkoutRequest request) {
        UUID workoutId = workoutFacade.createWorkout(loginUserId, request).workoutId();

        return getWorkout(loginUserId, workoutId);
    }
}
