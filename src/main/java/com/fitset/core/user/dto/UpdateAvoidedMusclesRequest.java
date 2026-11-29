package com.fitset.core.user.dto;

import com.fitset.core.user.domain.UserAvoidedMuscle;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UpdateAvoidedMusclesRequest(@NotNull List<@NotNull UUID> muscleIds) {

    public Set<UUID> distinctMuscleIds() {
        return Set.copyOf(muscleIds);
    }

    public List<UserAvoidedMuscle> toAvoidedMuscles(UUID userId) {
        return distinctMuscleIds().stream()
                .map(muscleId -> new UserAvoidedMuscle(userId, muscleId))
                .toList();
    }
}
