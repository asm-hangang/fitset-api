package com.fitset.user.avoidedmuscle;

import com.fitset.user.avoidedmuscle.domain.UserAvoidedMuscle;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserAvoidedMuscleReader {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    public List<UUID> readMuscleIdsOwnedBy(UUID userId) {
        return userAvoidedMuscleRepository.findAllByUserId(userId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();
    }
}
