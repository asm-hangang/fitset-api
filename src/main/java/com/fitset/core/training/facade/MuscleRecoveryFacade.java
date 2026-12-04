package com.fitset.core.training.facade;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.domain.MuscleFatigue;
import com.fitset.core.training.domain.MuscleRecovery;
import com.fitset.core.training.domain.RecoveryCapacity;
import com.fitset.core.training.domain.RecoveryWindow;
import com.fitset.core.training.dto.MuscleRecoveryListResponse;
import com.fitset.core.training.service.MuscleRecoveryService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class MuscleRecoveryFacade {

    private final MuscleRecoveryService muscleRecoveryService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;

    @Transactional(readOnly = true)
    public MuscleRecoveryListResponse getMuscleRecoveries(UUID loginUserId) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = exerciseService.getAllMuscles();
        RecoveryWindow window = RecoveryWindow.of(muscles, now);

        List<ExerciseLoad> loads = muscleRecoveryService.getExerciseLoads(loginUserId, window.from(), window.to());
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIdsOf(loads));

        UserProfile profile = profileService.getMyProfile(loginUserId);
        RecoveryCapacity capacity = RecoveryCapacity.of(profile.getLevel());

        List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now);
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(fatigues, capacity, now);

        return MuscleRecoveryListResponse.of(recoveries, muscles);
    }

    private static List<UUID> exerciseIdsOf(List<ExerciseLoad> loads) {
        return loads.stream().map(ExerciseLoad::exerciseId).toList();
    }
}
