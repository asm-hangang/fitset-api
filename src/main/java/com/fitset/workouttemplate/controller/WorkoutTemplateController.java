package com.fitset.workouttemplate.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.common.page.PageSlice;
import com.fitset.exercise.service.ExerciseService;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import com.fitset.workouttemplate.service.WorkoutTemplateService;
import jakarta.validation.Valid;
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
public class WorkoutTemplateController implements WorkoutTemplateApi {

    private final WorkoutTemplateService workoutTemplateService;
    private final ExerciseService exerciseService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/routines", version = "1")
    public PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        PageSlice<WorkoutTemplate> slice = workoutTemplateService.getWorkoutTemplates(loginUserId, page, limit);

        return PaginationResponse.of(slice.map(WorkoutTemplateSummaryResponse::of));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/routines/{workoutTemplateId}", version = "1")
    public WorkoutTemplateDetailResponse getWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId
    ) {
        WorkoutTemplate workoutTemplate = workoutTemplateService.getWorkoutTemplate(loginUserId, workoutTemplateId);

        return WorkoutTemplateDetailResponse.of(
                workoutTemplate, exerciseService.getExercises(workoutTemplate.exerciseIds()));
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(path = "/routines", version = "1")
    public CreateWorkoutTemplateResponse createWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutTemplateRequest request
    ) {
        return new CreateWorkoutTemplateResponse(
                workoutTemplateService.createWorkoutTemplate(request.toNewWorkoutTemplate(loginUserId)));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(path = "/routines/{workoutTemplateId}", version = "1")
    public void updateWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId,
            @Valid @RequestBody CreateWorkoutTemplateRequest request
    ) {
        workoutTemplateService.updateWorkoutTemplate(
                loginUserId, workoutTemplateId, request.toNewWorkoutTemplate(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping(path = "/routines/{workoutTemplateId}", version = "1")
    public void deleteWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutTemplateId
    ) {
        workoutTemplateService.deleteWorkoutTemplate(loginUserId, workoutTemplateId);
    }
}
