package com.fitset.api.recovery.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.recovery.usecase.output.MuscleRecoveryOutput;
import com.fitset.api.user.service.ProfileVerificationService;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.MuscleFatigue;
import com.fitset.core.domain.recovery.MuscleRecovery;
import com.fitset.core.domain.recovery.RecoveryCapacity;
import com.fitset.core.domain.recovery.RecoveryWindow;
import com.fitset.core.domain.recovery.repository.MuscleRecoveryQueryDslRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetMuscleRecoveriesUseCase {

    private final MuscleRecoveryQueryDslRepository muscleRecoveryQueryDslRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final ProfileVerificationService profileVerificationService;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<MuscleRecoveryOutput> items
    ) {

        static Output of(List<MuscleRecovery> recoveries, Collection<MuscleCategory> muscles) {
            Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

            return new Output(recoveries.stream()
                    .map(recovery -> MuscleRecoveryOutput.of(recovery, muscleById.get(recovery.muscleId())))
                    .toList());
        }
    }

    public Output execute(Input input) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<ExerciseLoad> loads = muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(
                input.loginUserId(), RecoveryWindow.of(muscles, now));
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                loads.stream().map(ExerciseLoad::exerciseId).toList());
        RecoveryCapacity capacity = RecoveryCapacity.of(profileVerificationService.getProfile(input.loginUserId()).getLevel());

        return Output.of(
                MuscleRecovery.ofAll(MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now), capacity, now),
                muscles);
    }
}
