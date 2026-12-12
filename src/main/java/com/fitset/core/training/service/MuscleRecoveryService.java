package com.fitset.core.training.service;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.domain.MuscleFatigue;
import com.fitset.core.training.domain.MuscleRecovery;
import com.fitset.core.training.domain.RecoveryCapacity;
import com.fitset.core.training.domain.RecoveryWindow;
import com.fitset.core.training.dto.MuscleRecoveryListResponse;
import com.fitset.core.training.repository.WorkoutExerciseSetRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MuscleRecoveryService {

    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserProfileRepository userProfileRepository;

    @Transactional(readOnly = true)
    public MuscleRecoveryListResponse getMuscleRecoveries(UUID loginUserId) {
        Instant now = Instant.now();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        RecoveryWindow window = RecoveryWindow.of(muscles, now);

        List<ExerciseLoad> loads = workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(
                loginUserId, window.from(), window.to());
        ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(exerciseRepository.findAllByIdIn(exerciseIdsOf(loads)));

        UserProfile profile = getMyProfile(loginUserId);
        RecoveryCapacity capacity = RecoveryCapacity.of(profile.getLevel());

        List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now);
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(fatigues, capacity, now);

        return MuscleRecoveryListResponse.of(recoveries, muscles);
    }

    private static List<UUID> exerciseIdsOf(List<ExerciseLoad> loads) {
        return loads.stream().map(ExerciseLoad::exerciseId).toList();
    }

    private UserProfile getMyProfile(UUID loginUserId) {
        return userProfileRepository
                .findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }
}
