package com.fitset.api.recovery.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.recovery.MuscleRecovery;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record MuscleRecoveryListResponse(
        List<MuscleRecoveryResponse> items
) {

    public record MuscleRecoveryResponse(
            UUID muscleId,
            String name,
            int recoveryRate,
            @Nullable Instant readyAt
    ) {
    }

    public static MuscleRecoveryListResponse of(List<MuscleRecovery> recoveries, List<MuscleCategory> muscles) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return new MuscleRecoveryListResponse(recoveries.stream()
                .map(recovery -> new MuscleRecoveryResponse(
                        recovery.muscleId(),
                        requireNonNull(muscleById.get(recovery.muscleId())).getName(),
                        recovery.recoveryRate(),
                        recovery.readyAt()))
                .toList());
    }
}
