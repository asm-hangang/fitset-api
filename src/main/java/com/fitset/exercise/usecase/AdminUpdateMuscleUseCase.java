package com.fitset.exercise.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateMuscleUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID muscleId,
            String name,
            String description,
            int recoveryHalfLifeHours
    ) {
    }

    public void execute(Input input) {
        MuscleCategory muscle = muscleCategoryRepository.findById(input.muscleId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND));
        muscle.update(input.name(), input.description(), input.recoveryHalfLifeHours());

        muscleCategoryRepository.save(muscle);
    }
}
