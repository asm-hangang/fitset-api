package com.fitset.admin.exercise.usecase;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.infra.media.MediaStorage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateExerciseThumbnailUseCase {

    private static final String DIRECTORY = "thumbnails";

    private final ExerciseRepository exerciseRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID exerciseId,
            @Nullable String contentType,
            byte[] content
    ) {
    }

    @Transactional
    public void execute(Input input) {
        Exercise exercise = exerciseRepository.getById(input.exerciseId());

        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = exercise.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(DIRECTORY, type, input.content());
        exercise.changeThumbnail(thumbnailKey);

        exerciseRepository.save(exercise);
        mediaStorage.delete(previousKey);
    }
}
