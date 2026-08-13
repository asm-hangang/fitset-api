package com.fitset.routine;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RoutineWriter {

    private final RoutineRepository routineRepository;

    public Routine append(Routine routine) {
        return routineRepository.save(routine);
    }

    // 변경은 더티 체킹으로 반영되지만, 응답을 만들기 전에 제약 위반을 드러내려고 밀어낸다.
    public void flush() {
        routineRepository.flush();
    }

    public void remove(Routine routine) {
        routineRepository.delete(routine);
    }
}
