package com.fitset.api.exercise.usecase.mapper;

import com.fitset.api.exercise.usecase.GetMusclesUseCase.Output;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;

public final class GetMusclesMapper {

    private GetMusclesMapper() {
    }

    public static Output toOutput(List<MuscleCategory> muscles, MediaProperties mediaProperties) {
        return new Output(muscles.stream()
                .map(muscle -> new Output.Muscle(
                        muscle.getId(),
                        muscle.getName(),
                        muscle.getDescription(),
                        mediaProperties.url(muscle.getThumbnailKey())))
                .toList());
    }
}
