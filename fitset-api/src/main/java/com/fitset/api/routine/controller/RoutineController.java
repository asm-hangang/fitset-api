package com.fitset.api.routine.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.routine.controller.dto.CreateRoutineRequest;
import com.fitset.api.routine.controller.dto.UpdateRoutineRequest;
import com.fitset.api.routine.usecase.CreateRoutineUseCase;
import com.fitset.api.routine.usecase.DeleteRoutineUseCase;
import com.fitset.api.routine.usecase.GetRoutineUseCase;
import com.fitset.api.routine.usecase.GetRoutinesUseCase;
import com.fitset.api.routine.usecase.UpdateRoutineUseCase;
import jakarta.validation.Valid;
import java.time.Instant;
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
public class RoutineController {

    private final GetRoutinesUseCase getRoutinesUseCase;
    private final GetRoutineUseCase getRoutineUseCase;
    private final CreateRoutineUseCase createRoutineUseCase;
    private final UpdateRoutineUseCase updateRoutineUseCase;
    private final DeleteRoutineUseCase deleteRoutineUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines")
    public GetRoutinesUseCase.Output getRoutines(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) Instant updatedSince,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getRoutinesUseCase.execute(
                new GetRoutinesUseCase.Input(loginUserId, updatedSince, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines/{routineId}")
    public GetRoutineUseCase.Output getRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        return getRoutineUseCase.execute(new GetRoutineUseCase.Input(loginUserId, routineId));
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/routines")
    public CreateRoutineUseCase.Output createRoutine(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateRoutineRequest request
    ) {
        return createRoutineUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/routines/{routineId}")
    public void updateRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId,
            @Valid @RequestBody UpdateRoutineRequest request
    ) {
        updateRoutineUseCase.execute(request.toInput(loginUserId, routineId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/routines/{routineId}")
    public void deleteRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        deleteRoutineUseCase.execute(new DeleteRoutineUseCase.Input(loginUserId, routineId));
    }
}
