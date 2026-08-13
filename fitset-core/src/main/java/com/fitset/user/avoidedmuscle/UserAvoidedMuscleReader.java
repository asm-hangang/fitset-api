package com.fitset.user.avoidedmuscle;

import com.fitset.common.Implement;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserAvoidedMuscleReader {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    public List<UUID> readMuscleIdsOwnedBy(UUID userId) {
        return userAvoidedMuscleRepository.findAllByUserId(userId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();
    }
}
