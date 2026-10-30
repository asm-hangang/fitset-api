package com.fitset.api.user.option;

import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateAvoidedMusclesUseCase {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId,
            List<UUID> muscleIds
    ) {
    }

    @Transactional
    public void execute(Input input) {
        Set<UUID> muscleIds = Set.copyOf(input.muscleIds());
        muscleCategoryRepository.verifyAllExistByIdIn(muscleIds);

        userAvoidedMuscleRepository.deleteAllByUserId(input.loginUserId());
        List<UserAvoidedMuscle> avoidedMuscles = toAvoidedMuscles(input.loginUserId(), muscleIds);
        userAvoidedMuscleRepository.saveAll(avoidedMuscles);
    }

    private List<UserAvoidedMuscle> toAvoidedMuscles(UUID userId, Set<UUID> muscleIds) {
        return muscleIds.stream().map(muscleId -> new UserAvoidedMuscle(userId, muscleId)).toList();
    }
}
