package com.fitset.user.avoidedmuscle;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record AvoidedMuscleReplaceRequest(
        @NotNull List<UUID> muscleIds
) {
}
