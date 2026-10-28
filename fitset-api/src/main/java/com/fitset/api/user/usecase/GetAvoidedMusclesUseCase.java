package com.fitset.api.user.usecase;

import com.fitset.api.user.usecase.mapper.GetAvoidedMusclesMapper;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.user.UserAvoidedMuscle;
import com.fitset.core.domain.user.repository.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetAvoidedMusclesUseCase {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<Muscle> items
    ) {

        public record Muscle(
                UUID muscleId,
                String name
        ) {
        }
    }

    public Output execute(Input input) {
        List<UUID> muscleIds = userAvoidedMuscleRepository.findAllByUserId(input.loginUserId()).stream()
                        .map(UserAvoidedMuscle::getMuscleId)
                        .toList();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIds);

        return GetAvoidedMusclesMapper.toOutput(muscles);
    }
}
