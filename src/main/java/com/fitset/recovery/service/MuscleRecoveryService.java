package com.fitset.recovery.service;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.MuscleReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.recovery.dao.MuscleRecoveryDao;
import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.MuscleFatigue;
import com.fitset.recovery.domain.MuscleRecovery;
import com.fitset.recovery.domain.RecoveryCapacity;
import com.fitset.recovery.domain.RecoveryWindow;
import com.fitset.user.component.UserProfileReader;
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
    private final MuscleReader muscleReader;
    private final ExerciseReader exerciseReader;
    private final UserProfileReader userProfileReader;

    public List<MuscleRecovery> getMuscleRecoveries(UUID loginUserId) {
        Instant now = Instant.now();
        List<Muscle> muscles = muscleReader.readAll();
        List<ExerciseLoad> loads =
                muscleRecoveryDao.findExerciseLoadsOwnedBy(loginUserId, RecoveryWindow.of(muscles, now));
        List<Exercise> exercises = exerciseReader.readAllByIds(
                loads.stream().map(ExerciseLoad::exerciseId).toList());
        RecoveryCapacity capacity = RecoveryCapacity.of(userProfileReader.read(loginUserId).level());

        return MuscleRecovery.ofAll(MuscleFatigue.foldAll(loads, exercises, muscles, now), capacity, now);
    }
}
