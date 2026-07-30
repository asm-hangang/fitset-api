package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.List;

public record MuscleListResponse(List<MuscleResponse> muscles) {

    public static MuscleListResponse from(List<Muscle> muscles) {
        return new MuscleListResponse(muscles.stream().map(MuscleResponse::from).toList());
    }
}
