package com.fitset.workout.implement;

import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
