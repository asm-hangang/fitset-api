package com.fitset.core.training.service;

import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.repository.WorkoutExerciseSetRepository;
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

    @Transactional(readOnly = true)
    public List<ExerciseLoad> getExerciseLoads(UUID loginUserId, Instant from, Instant to) {
        return workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(loginUserId, from, to);
    }
}
