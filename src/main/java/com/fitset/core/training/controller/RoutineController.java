package com.fitset.core.training.controller;

import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.service.RoutineService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import jakarta.validation.Valid;
import java.time.Instant;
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
public class RoutineController {

    private final RoutineService routineService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines")
    public RoutineListResponse getRoutines(
            @LoginUser UUID loginUserId,
            @RequestParam @Nullable Instant updatedSince,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return routineService.getRoutines(loginUserId, updatedSince, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines/{routineId}")
    public RoutineDetailResponse getRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        return routineService.getRoutine(loginUserId, routineId);
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/routines")
    public CreateRoutineResponse createRoutine(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateRoutineRequest request
    ) {
        return routineService.createRoutine(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/routines/{routineId}")
    public void updateRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId,
            @Valid @RequestBody UpdateRoutineRequest request
    ) {
        routineService.updateRoutine(loginUserId, routineId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/routines/{routineId}")
    public void deleteRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        routineService.deleteRoutine(loginUserId, routineId);
    }
}
