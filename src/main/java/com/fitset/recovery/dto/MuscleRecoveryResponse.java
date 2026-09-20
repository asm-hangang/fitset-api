package com.fitset.recovery.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.entity.MuscleEntity;
import com.fitset.recovery.domain.MuscleRecovery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record MuscleRecoveryResponse(
        UUID muscleId,
        String name,
        int recoveryRate,
        Instant readyAt
) {

    public static List<MuscleRecoveryResponse> ofAll(
            List<MuscleRecovery> recoveries,
            Collection<MuscleEntity> muscles
    ) {
        Map<UUID, MuscleEntity> musclesById =
                muscles.stream().collect(toMap(MuscleEntity::getId, identity()));

        return recoveries.stream()
                .map(recovery -> of(recovery, musclesById.get(recovery.muscleId())))
                .toList();
    }

    private static MuscleRecoveryResponse of(MuscleRecovery recovery, MuscleEntity muscle) {
        return new MuscleRecoveryResponse(
                muscle.getId(), muscle.getName(), recovery.recoveryRate(), recovery.readyAt());
    }
}
