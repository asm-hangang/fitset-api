package com.fitset.user.usecase;

import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.MuscleRepository;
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
    private final MuscleRepository muscleRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<AvoidedMuscleOutput> items
    ) {

        static Output of(List<Muscle> muscles) {
            return new Output(muscles.stream().map(AvoidedMuscleOutput::of).toList());
        }
    }

    public Output execute(Input input) {
        return Output.of(muscleRepository.findAllByIdIn(
                userAvoidedMuscleRepository.findAllByUserId(input.loginUserId()).stream()
                        .map(UserAvoidedMuscle::getMuscleId)
                        .toList()));
    }
}
