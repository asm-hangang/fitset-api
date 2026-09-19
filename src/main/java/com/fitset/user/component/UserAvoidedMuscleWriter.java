package com.fitset.user.component;

import com.fitset.user.entity.UserAvoidedMuscleEntity;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserAvoidedMuscleWriter {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    public void replaceAll(UUID userId, List<UUID> muscleIds) {
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> new UserAvoidedMuscleEntity(userId, muscleId))
                .toList());
    }
}
