package com.fitset.exercise.usecase;

import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.exercise.usecase.output.MuscleOutput;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetMusclesUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<MuscleOutput> items
    ) {

        static Output of(List<MuscleCategory> muscles, MediaProperties mediaProperties) {
            return new Output(muscles.stream().map(muscle -> MuscleOutput.of(muscle, mediaProperties)).toList());
        }
    }

    public Output execute() {
        return Output.of(muscleCategoryRepository.findAll(), mediaProperties);
    }
}
