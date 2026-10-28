package com.fitset.admin.exercise.usecase;

import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import java.util.UUID;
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

    public Output execute() {
        return new Output(muscleCategoryRepository.findAll().stream()
                .map(muscle -> new Output.Muscle(
                        muscle.getId(),
                        muscle.getName(),
                        muscle.getDescription(),
                        muscle.getRecoveryHalfLifeHours(),
                        mediaProperties.url(muscle.getThumbnailKey())))
                .toList());
    }
}
