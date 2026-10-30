package com.fitset.api.recovery;

import com.fitset.api.recovery.dto.MuscleRecoveryListResponse;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.MuscleFatigue;
import com.fitset.core.domain.recovery.MuscleRecovery;
import com.fitset.core.domain.recovery.RecoveryCapacity;
import com.fitset.core.domain.recovery.RecoveryWindow;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.WorkoutExerciseSetRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MuscleRecoveryService {

    private final MuscleCategoryRepository muscleCategoryRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    @Transactional(readOnly = true)
    public MuscleRecoveryListResponse getMuscleRecoveries(UUID loginUserId) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        RecoveryWindow window = RecoveryWindow.of(muscles, now);

        List<ExerciseLoad> loads = workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(
                loginUserId, window.from(), window.to());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIdsOf(loads));

        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);
        RecoveryCapacity capacity = RecoveryCapacity.of(profile.getLevel());

        List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now);
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(fatigues, capacity, now);

        return MuscleRecoveryListResponse.of(recoveries, muscles);
    }

    private List<UUID> exerciseIdsOf(List<ExerciseLoad> loads) {
        return loads.stream().map(ExerciseLoad::exerciseId).toList();
    }
}
