package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record MuscleListResponse(List<InnerMuscleResponse> muscles) {

    public static MuscleListResponse from(List<Muscle> muscles, MediaUrlFactory mediaUrlFactory) {
        return new MuscleListResponse(
                muscles.stream().map(muscle -> InnerMuscleResponse.from(muscle, mediaUrlFactory)).toList());
    }

    public record InnerMuscleResponse(UUID id, String name, String thumbnailUrl) {

        public static InnerMuscleResponse from(Muscle muscle, MediaUrlFactory mediaUrlFactory) {
            return new InnerMuscleResponse(
                    muscle.getId(), muscle.getName(), mediaUrlFactory.muscleThumbnailUrl(muscle.getSlug()));
        }
    }
}
