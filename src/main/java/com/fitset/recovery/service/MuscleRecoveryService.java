package com.fitset.recovery.service;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.recovery.dao.MuscleRecoveryDao;
import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.MuscleFatigue;
import com.fitset.recovery.domain.MuscleRecovery;
import com.fitset.recovery.domain.RecoveryCapacity;
import com.fitset.recovery.domain.RecoveryWindow;
import com.fitset.recovery.dto.MuscleRecoveryResponse;
import com.fitset.user.entity.UserProfileEntity;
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
        List<MuscleEntity> muscles = muscleRepository.findAll();
        List<ExerciseLoad> loads =
                muscleRecoveryDao.findExerciseLoadsOwnedBy(loginUserId, RecoveryWindow.of(muscles, now));
        List<ExerciseMuscleEntity> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                loads.stream().map(ExerciseLoad::exerciseId).toList());
        UserProfileEntity profile = userProfileRepository.findByUserId(loginUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
        List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(
                MuscleFatigue.foldAll(loads, exerciseMuscles, muscles, now),
                RecoveryCapacity.of(profile.getLevel()), now);

        return MuscleRecoveryResponse.ofAll(recoveries, muscles);
    }
}
