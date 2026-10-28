package com.fitset.api.recovery;

import com.fitset.api.recovery.mapper.GetMuscleRecoveriesMapper;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.MuscleFatigue;
import com.fitset.core.domain.recovery.MuscleRecovery;
import com.fitset.core.domain.recovery.MuscleRecoveryQueryDslRepository;
import com.fitset.core.domain.recovery.RecoveryCapacity;
import com.fitset.core.domain.recovery.RecoveryWindow;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
                @Nullable Instant readyAt
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        RecoveryWindow window = RecoveryWindow.of(muscles, now);

        List<ExerciseLoad> loads = muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(
                input.loginUserId(), window);
        List<UUID> exerciseIds = exerciseIdsOf(loads);
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);

        UserProfile profile = userProfileRepository.getMyProfile(input.loginUserId());
        RecoveryCapacity capacity = RecoveryCapacity.of(profile.getLevel());

        List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now);
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(fatigues, capacity, now);

        return GetMuscleRecoveriesMapper.toOutput(recoveries, muscles);
    }

    private List<UUID> exerciseIdsOf(List<ExerciseLoad> loads) {
        return loads.stream().map(ExerciseLoad::exerciseId).toList();
    }
}
