package com.fitset.api.recovery.usecase;

import com.fitset.api.recovery.usecase.mapper.GetMuscleRecoveriesMapper;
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
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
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
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<MuscleRecovery> items
    ) {

        public record MuscleRecovery(
                UUID muscleId,
                String name,
                int recoveryRate,
                Instant readyAt
        ) {
        }
    }

    public Output execute(Input input) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        RecoveryWindow window = RecoveryWindow.of(muscles, now);
        List<ExerciseLoad> loads = muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(
                input.loginUserId(), window);
        List<UUID> exerciseIds = loads.stream().map(ExerciseLoad::exerciseId).toList();
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        UserProfile profile = userProfileRepository.getMyProfile(input.loginUserId());
        RecoveryCapacity capacity = RecoveryCapacity.of(profile.getLevel());
        List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now);
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(fatigues, capacity, now);

        return GetMuscleRecoveriesMapper.toOutput(recoveries, muscles);
    }
}
