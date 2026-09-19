package com.fitset.workouttemplate.dto;

import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutSetTemplate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateWorkoutTemplateRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public NewWorkoutTemplate toNewWorkoutTemplate(UUID userId) {
        return new NewWorkoutTemplate(userId, name, Boolean.TRUE.equals(isAiGenerated),
                exercises.stream().map(InnerExerciseRequest::toNewWorkoutExerciseTemplate).toList());
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {

        NewWorkoutExerciseTemplate toNewWorkoutExerciseTemplate() {
            return new NewWorkoutExerciseTemplate(
                    exerciseId, sets.stream().map(InnerSetRequest::toNewWorkoutSetTemplate).toList());
        }
    }

    public record InnerSetRequest(
            @PositiveOrZero BigDecimal defaultWeight,
            @PositiveOrZero Integer targetReps,
            @PositiveOrZero Integer targetDuration
    ) {

        NewWorkoutSetTemplate toNewWorkoutSetTemplate() {
            return new NewWorkoutSetTemplate(
                    defaultWeight == null ? BigDecimal.ZERO : defaultWeight,
                    targetReps == null ? 0 : targetReps,
                    targetDuration == null ? 0 : targetDuration);
        }
    }
}
