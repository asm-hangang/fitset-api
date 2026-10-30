package com.fitset.admin.exercise.dto;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;

public record MuscleListResponse(
        List<MuscleResponse> items
) {

    public record MuscleResponse(
            UUID id,
            String name,
            String description,
            int recoveryHalfLifeHours,
            String thumbnailUrl
    ) {
    }

    public static MuscleListResponse of(List<MuscleCategory> muscles, MediaProperties mediaProperties) {
        return new MuscleListResponse(muscles.stream()
                .map(muscle -> new MuscleResponse(
                        muscle.getId(),
                        muscle.getName(),
                        muscle.getDescription(),
                        muscle.getRecoveryHalfLifeHours(),
                        mediaProperties.url(muscle.getThumbnailKey())))
                .toList());
    }
}
