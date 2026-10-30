package com.fitset.api.user.option;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetAvoidedMusclesUseCase {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<Muscle> items
    ) {

        public record Muscle(
                UUID muscleId,
                String name
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        List<UserAvoidedMuscle> avoidedMuscles = userAvoidedMuscleRepository.findAllByUserId(input.loginUserId());
        List<UUID> muscleIds = muscleIdsOf(avoidedMuscles);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIds);

        return toOutput(muscles);
    }

    private List<UUID> muscleIdsOf(List<UserAvoidedMuscle> avoidedMuscles) {
        return avoidedMuscles.stream().map(UserAvoidedMuscle::getMuscleId).toList();
    }

    private Output toOutput(List<MuscleCategory> muscles) {
        return new Output(muscles.stream().map(muscle -> new Output.Muscle(muscle.getId(), muscle.getName())).toList());
    }
}
