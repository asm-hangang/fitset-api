package com.fitset.api.user.usecase.mapper;

import com.fitset.api.user.usecase.GetAvoidedMusclesUseCase.Output;
import com.fitset.core.domain.exercise.MuscleCategory;
import java.util.List;

public final class GetAvoidedMusclesMapper {

    private GetAvoidedMusclesMapper() {
    }

    public static Output toOutput(List<MuscleCategory> muscles) {
        return new Output(muscles.stream().map(muscle -> new Output.Muscle(muscle.getId(), muscle.getName())).toList());
    }
}
