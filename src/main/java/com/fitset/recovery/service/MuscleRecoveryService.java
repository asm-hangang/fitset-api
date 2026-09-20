package com.fitset.recovery.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.recovery.dao.MuscleRecoveryDao;
import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.MuscleFatigue;
import com.fitset.recovery.domain.MuscleRecovery;
import com.fitset.recovery.domain.RecoveryCapacity;
import com.fitset.recovery.domain.RecoveryWindow;
import com.fitset.recovery.dto.MuscleRecoveryResponse;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MuscleRecoveryService {

    private final MuscleRecoveryDao muscleRecoveryDao;
    private final MuscleRepository muscleRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final UserProfileRepository userProfileRepository;

    public List<MuscleRecoveryResponse> getMuscleRecoveries(UUID loginUserId) {
        Instant now = Instant.now();
        List<Muscle> muscles = muscleRepository.findAll();
        List<ExerciseLoad> loads =
                muscleRecoveryDao.findExerciseLoadsOwnedBy(loginUserId, RecoveryWindow.of(muscles, now));
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                loads.stream().map(ExerciseLoad::exerciseId).toList());
        UserProfile profile = userProfileRepository.findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(
                MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now),
                RecoveryCapacity.of(profile.getLevel()), now);

        return MuscleRecoveryResponse.ofAll(recoveries, muscles);
    }
}
