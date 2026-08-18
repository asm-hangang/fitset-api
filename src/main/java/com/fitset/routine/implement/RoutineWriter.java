package com.fitset.routine.implement;

import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
