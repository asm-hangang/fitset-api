package com.fitset.user.avoidedmuscle;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserAvoidedMuscleWriter {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    // 부분 수정이 아니라 통째 교체다. 지우고 다시 넣는다.
    public void replaceAll(UUID userId, List<UUID> muscleIds) {
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> UserAvoidedMuscle.create(userId, muscleId))
                .toList());
    }
}
