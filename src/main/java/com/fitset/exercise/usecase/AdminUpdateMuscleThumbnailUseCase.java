package com.fitset.exercise.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.client.MediaStorage;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.domain.ImageType;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateMuscleThumbnailUseCase {

    private static final String DIRECTORY = "muscles";

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID muscleId,
            String contentType,
            byte[] content
    ) {
    }

    public void execute(Input input) {
        MuscleCategory muscle = muscleCategoryRepository.findById(input.muscleId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND));
        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = muscle.getThumbnailKey();
        muscle.changeThumbnail(mediaStorage.upload(DIRECTORY, type, input.content()));

        muscleCategoryRepository.save(muscle);
        mediaStorage.delete(previousKey);
    }
}
