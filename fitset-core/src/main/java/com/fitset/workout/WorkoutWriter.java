package com.fitset.workout;

import com.fitset.common.Implement;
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
