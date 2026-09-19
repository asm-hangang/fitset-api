package com.fitset.stats.service;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.stats.component.WorkoutStatsFinder;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutStats;
import com.fitset.stats.domain.WorkoutTotal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutStatsService {

    private final WorkoutStatsFinder workoutStatsFinder;
    private final ExerciseReader exerciseReader;

    public WorkoutStats getWorkoutStats(UUID loginUserId, String from, String to) {
        StatsPeriod period = new StatsPeriod(from, to);
        WorkoutTotal total = workoutStatsFinder.findTotalOwnedBy(loginUserId, period);
        List<ExerciseVolume> volumes = workoutStatsFinder.findExerciseVolumesOwnedBy(loginUserId, period);
        List<Exercise> exercises = exerciseReader.readAllByIds(
                volumes.stream().map(ExerciseVolume::exerciseId).toList());

        return WorkoutStats.of(period, total, volumes, exercises);
    }
}
