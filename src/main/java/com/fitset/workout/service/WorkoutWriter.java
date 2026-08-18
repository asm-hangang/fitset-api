package com.fitset.workout.service;

import com.fitset.common.Implement;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class WorkoutWriter {

    private final WorkoutRepository workoutRepository;

    public Workout append(Workout workout) {
        return workoutRepository.save(workout);
    }

    public void flush() {
        workoutRepository.flush();
    }

    public void remove(Workout workout) {
        workoutRepository.delete(workout);
    }
}
