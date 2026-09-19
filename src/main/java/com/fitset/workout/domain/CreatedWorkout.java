package com.fitset.workout.domain;

import java.util.List;
import java.util.UUID;

public record CreatedWorkout(
        UUID id,
        List<PersonalRecord> newPersonalRecords
) {
}
