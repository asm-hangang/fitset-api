package com.fitset.exercise.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.client.MediaStorage;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ImageType;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateExerciseThumbnailUseCase {

    private static final String DIRECTORY = "thumbnails";

    private final ExerciseRepository exerciseRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID exerciseId,
            String contentType,
            byte[] content
    ) {
    }

    public void execute(Input input) {
        Exercise exercise = exerciseRepository.findById(input.exerciseId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = exercise.getThumbnailKey();
        exercise.changeThumbnail(mediaStorage.upload(DIRECTORY, type, input.content()));

        exerciseRepository.save(exercise);
        mediaStorage.delete(previousKey);
    }
}
