package com.fitset.recovery.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.MuscleFatigue;
import com.fitset.recovery.domain.MuscleRecovery;
import com.fitset.recovery.domain.RecoveryCapacity;
import com.fitset.recovery.domain.RecoveryWindow;
import com.fitset.recovery.repository.MuscleRecoveryQueryDslRepository;
import com.fitset.recovery.usecase.output.MuscleRecoveryOutput;
import com.fitset.user.service.UserProfileService;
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
    private final UserProfileService userProfileService;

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
        RecoveryCapacity capacity = RecoveryCapacity.of(userProfileService.getProfile(input.loginUserId()).getLevel());

        return Output.of(
                MuscleRecovery.ofAll(MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now), capacity, now),
                muscles);
    }
}
