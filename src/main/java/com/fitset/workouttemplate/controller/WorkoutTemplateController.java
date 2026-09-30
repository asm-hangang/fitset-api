package com.fitset.workouttemplate.controller;

import com.fitset._config.LoginUser;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateResponse;
import com.fitset.workouttemplate.dto.UpdateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import com.fitset.workouttemplate.service.WorkoutTemplateService;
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
public class WorkoutTemplateController {

    private final WorkoutTemplateService workoutTemplateService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines")
    public PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            @LoginUser UUID loginUserId,
            @RequestParam(required = false) Instant updatedSince,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return workoutTemplateService.getWorkoutTemplates(loginUserId, updatedSince, page, limit);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines/{workoutTemplateId}")
    public WorkoutTemplateDetailResponse getWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId
    ) {
        return workoutTemplateService.getWorkoutTemplate(loginUserId, workoutTemplateId);
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/routines")
    public CreateWorkoutTemplateResponse createWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutTemplateRequest request
    ) {
        return new CreateWorkoutTemplateResponse(workoutTemplateService
                .findWorkoutTemplateId(loginUserId, request.clientId())
                .orElseGet(() -> workoutTemplateService.createWorkoutTemplate(loginUserId, request)));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/routines/{workoutTemplateId}")
    public void updateWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId,
            @Valid @RequestBody UpdateWorkoutTemplateRequest request
    ) {
        workoutTemplateService.updateWorkoutTemplate(loginUserId, workoutTemplateId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/routines/{workoutTemplateId}")
    public void deleteWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId
    ) {
        workoutTemplateService.deleteWorkoutTemplate(loginUserId, workoutTemplateId);
    }
}
