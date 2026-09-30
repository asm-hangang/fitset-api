package com.fitset.workouttemplate.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest.InnerExerciseRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UpdateWorkoutTemplateRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public WorkoutTemplate toWorkoutTemplate(UUID userId, UUID clientId) {
        return new CreateWorkoutTemplateRequest(clientId, name, isAiGenerated, exercises).toWorkoutTemplate(userId);
    }
}
