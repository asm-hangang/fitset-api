package com.fitset.admin.exercise.usecase;

import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.infra.media.MediaStorage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateMuscleThumbnailUseCase {

    private static final String DIRECTORY = "muscles";

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID muscleId,
            @Nullable String contentType,
            byte[] content
    ) {
    }

    @Transactional
    public void execute(Input input) {
        MuscleCategory muscle = muscleCategoryRepository.getById(input.muscleId());

        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = muscle.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(DIRECTORY, type, input.content());
        muscle.changeThumbnail(thumbnailKey);

        muscleCategoryRepository.save(muscle);
        mediaStorage.delete(previousKey);
    }
}
