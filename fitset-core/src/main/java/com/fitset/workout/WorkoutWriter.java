package com.fitset.workout;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutWriter {

    private final WorkoutRepository workoutRepository;

    public Workout append(Workout workout) {
        return workoutRepository.save(workout);
    }

    // 변경은 더티 체킹으로 반영되지만, 응답을 만들기 전에 제약 위반을 드러내려고 밀어낸다.
    public void flush() {
        workoutRepository.flush();
    }

    public void remove(Workout workout) {
        workoutRepository.delete(workout);
    }
}
