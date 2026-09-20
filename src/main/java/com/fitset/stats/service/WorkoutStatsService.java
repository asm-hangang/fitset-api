package com.fitset.stats.service;

import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.stats.dao.WorkoutStatsDao;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.MuscleVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.stats.dto.WorkoutStatsResponse;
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
    private final MuscleRepository muscleRepository;

    public WorkoutStatsResponse getWorkoutStats(UUID loginUserId, LocalDate from, LocalDate to) {
        StatsPeriod period = new StatsPeriod(from, to);
        WorkoutTotal total = workoutStatsDao.findTotalOwnedBy(loginUserId, period);
        List<ExerciseVolume> volumes = workoutStatsDao.findExerciseVolumesOwnedBy(loginUserId, period);
        List<ExerciseMuscleEntity> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                volumes.stream().map(ExerciseVolume::exerciseId).toList());
        List<MuscleVolume> muscleDistribution = MuscleVolume.foldAll(volumes, exerciseMuscles);
        List<MuscleEntity> muscles = muscleRepository.findAllByIdIn(
                muscleDistribution.stream().map(MuscleVolume::muscleId).toList());

        return WorkoutStatsResponse.of(period, total, volumes, muscleDistribution, muscles);
    }
}
