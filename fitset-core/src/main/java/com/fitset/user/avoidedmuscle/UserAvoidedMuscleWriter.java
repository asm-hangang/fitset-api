package com.fitset.user.avoidedmuscle;

import com.fitset.common.Implement;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserAvoidedMuscleWriter {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    public void replaceAll(UUID userId, List<UUID> muscleIds) {
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> UserAvoidedMuscle.create(userId, muscleId))
                .toList());
    }
}
