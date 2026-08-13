package com.fitset.routine;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class RoutineWriter {

    private final RoutineRepository routineRepository;

    public Routine append(Routine routine) {
        return routineRepository.save(routine);
    }

    public void flush() {
        routineRepository.flush();
    }

    public void remove(Routine routine) {
        routineRepository.delete(routine);
    }
}
