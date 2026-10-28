package com.fitset.api.user.option.mapper;

import com.fitset.api.user.option.GetAvoidedMusclesUseCase.Output;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import java.util.List;

public final class GetAvoidedMusclesMapper {

    private GetAvoidedMusclesMapper() {
    }

    public static Output toOutput(List<MuscleCategory> muscles) {
        return new Output(muscles.stream().map(muscle -> new Output.Muscle(muscle.getId(), muscle.getName())).toList());
    }
}
