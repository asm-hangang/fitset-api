package com.fitset.admin.exercise.usecase;

import com.fitset.admin.exercise.usecase.output.AdminMuscleOutput;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetMusclesUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<AdminMuscleOutput> items
    ) {

        static Output of(List<MuscleCategory> muscles, MediaProperties mediaProperties) {
            return new Output(muscles.stream().map(muscle -> AdminMuscleOutput.of(muscle, mediaProperties)).toList());
        }
    }

    public Output execute() {
        return Output.of(muscleCategoryRepository.findAll(), mediaProperties);
    }
}
