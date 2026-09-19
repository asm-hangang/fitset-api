package com.fitset.stats.component;

import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.stats.repository.WorkoutStatsRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutStatsFinder {

    private final WorkoutStatsRepository workoutStatsRepository;

    public WorkoutTotal findTotalOwnedBy(UUID userId, StatsPeriod period) {
        return workoutStatsRepository.findTotalByUserIdInPeriod(userId, period);
    }

    public List<ExerciseVolume> findExerciseVolumesOwnedBy(UUID userId, StatsPeriod period) {
        return workoutStatsRepository.findExerciseVolumesByUserIdInPeriod(userId, period);
    }
}
