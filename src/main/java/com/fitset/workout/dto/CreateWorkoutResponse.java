package com.fitset.workout.dto;

import com.fitset.workout.domain.CreatedWorkout;
import java.util.List;
import java.util.UUID;

public record CreateWorkoutResponse(
        UUID workoutId,
        List<PersonalRecordResponse> newPersonalRecords
) {

    public static CreateWorkoutResponse of(CreatedWorkout createdWorkout) {
        return new CreateWorkoutResponse(
                createdWorkout.id(),
                createdWorkout.newPersonalRecords().stream().map(PersonalRecordResponse::of).toList());
    }
}
