package com.fitset.api.exercise;

import com.fitset.api.exercise.mapper.GetMusclesMapper;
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
@Transactional(readOnly = true)
public class GetMusclesUseCase {

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<Muscle> items
    ) {

        public record Muscle(
                UUID id,
                String name,
                String description,
                String thumbnailUrl
        ) {
        }
    }

    public Output execute() {
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();

        return GetMusclesMapper.toOutput(muscles, mediaProperties);
    }
}
