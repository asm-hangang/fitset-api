package com.fitset.admin.exercise;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetMusclesUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<Muscle> items
    ) {

        public record Muscle(
                UUID id,
                String name,
                String description,
                int recoveryHalfLifeHours,
                String thumbnailUrl
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute() {
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();

        return toOutput(muscles);
    }

    private Output toOutput(List<MuscleCategory> muscles) {
        return new Output(muscles.stream()
                .map(muscle -> new Output.Muscle(
                        muscle.getId(),
                        muscle.getName(),
                        muscle.getDescription(),
                        muscle.getRecoveryHalfLifeHours(),
                        mediaProperties.url(muscle.getThumbnailKey())))
                .toList());
    }
}
