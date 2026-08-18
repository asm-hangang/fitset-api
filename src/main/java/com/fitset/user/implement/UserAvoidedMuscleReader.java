package com.fitset.user.implement;

import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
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
