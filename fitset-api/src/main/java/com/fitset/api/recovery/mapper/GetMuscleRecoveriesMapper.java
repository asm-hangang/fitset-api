package com.fitset.api.recovery.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.recovery.GetMuscleRecoveriesUseCase.Output;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.recovery.MuscleRecovery;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GetMuscleRecoveriesMapper {

    private GetMuscleRecoveriesMapper() {
    }

    public static Output toOutput(List<MuscleRecovery> recoveries, List<MuscleCategory> muscles) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return new Output(recoveries.stream()
                .map(recovery -> new Output.MuscleRecovery(
                        recovery.muscleId(),
                        requireNonNull(muscleById.get(recovery.muscleId())).getName(),
                        recovery.recoveryRate(),
                        recovery.readyAt()))
                .toList());
    }
}
