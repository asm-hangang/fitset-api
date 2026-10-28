package com.fitset.admin.exercise.usecase.mapper;

import com.fitset.admin.exercise.usecase.AdminGetMusclesUseCase.Output;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;

public final class AdminGetMusclesMapper {

    private AdminGetMusclesMapper() {
    }

    public static Output toOutput(List<MuscleCategory> muscles, MediaProperties mediaProperties) {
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
