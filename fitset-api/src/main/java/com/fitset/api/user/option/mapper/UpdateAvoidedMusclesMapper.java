package com.fitset.api.user.option.mapper;

import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UpdateAvoidedMusclesMapper {

    private UpdateAvoidedMusclesMapper() {
    }

    public static List<UserAvoidedMuscle> toAvoidedMuscles(UUID userId, Set<UUID> muscleIds) {
        return muscleIds.stream().map(muscleId -> new UserAvoidedMuscle(userId, muscleId)).toList();
    }
}
