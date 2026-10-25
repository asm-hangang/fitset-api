package com.fitset.user.usecase;

import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import com.fitset.user.usecase.output.AvoidedMuscleOutput;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetAvoidedMusclesUseCase {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<AvoidedMuscleOutput> items
    ) {

        static Output of(List<MuscleCategory> muscles) {
            return new Output(muscles.stream().map(AvoidedMuscleOutput::of).toList());
        }
    }

    public Output execute(Input input) {
        return Output.of(muscleCategoryRepository.findAllByIdIn(
                userAvoidedMuscleRepository.findAllByUserId(input.loginUserId()).stream()
                        .map(UserAvoidedMuscle::getMuscleId)
                        .toList()));
    }
}
