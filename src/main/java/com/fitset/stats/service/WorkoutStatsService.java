package com.fitset.stats.service;

import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.stats.dao.WorkoutStatsDao;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutStats;
import com.fitset.stats.domain.WorkoutTotal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutStatsService {

    private final WorkoutStatsDao workoutStatsDao;
    private final ExerciseMuscleRepository exerciseMuscleRepository;

    public WorkoutStats getWorkoutStats(UUID loginUserId, LocalDate from, LocalDate to) {
        StatsPeriod period = new StatsPeriod(from, to);
        WorkoutTotal total = workoutStatsDao.findTotalOwnedBy(loginUserId, period);
        List<ExerciseVolume> volumes = workoutStatsDao.findExerciseVolumesOwnedBy(loginUserId, period);
        List<ExerciseMuscleEntity> muscles = exerciseMuscleRepository.findByExerciseIdIn(
                volumes.stream().map(ExerciseVolume::exerciseId).toList());

        return WorkoutStats.of(period, total, volumes, muscles);
    }
}
