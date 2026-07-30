package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record MuscleListResponse(List<InnerMuscleResponse> muscles) {

    public static MuscleListResponse from(List<Muscle> muscles) {
        return new MuscleListResponse(muscles.stream().map(InnerMuscleResponse::from).toList());
    }

    public record InnerMuscleResponse(UUID id, String name, String thumbnailUrl) {

        public static InnerMuscleResponse from(Muscle muscle) {
            return new InnerMuscleResponse(muscle.getId(), muscle.getName(), muscle.getThumbnailUrl());
        }
    }
}
