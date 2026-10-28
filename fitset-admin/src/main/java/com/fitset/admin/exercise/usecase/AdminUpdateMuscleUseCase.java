package com.fitset.admin.exercise.usecase;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateMuscleUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID muscleId,
            String name,
            String description,
            int recoveryHalfLifeHours
    ) {
    }

    @Transactional
    public void execute(Input input) {
        MuscleCategory muscle = muscleCategoryRepository.getById(input.muscleId());
        muscle.update(input.name(), input.description(), input.recoveryHalfLifeHours());

        muscleCategoryRepository.save(muscle);
    }
}
