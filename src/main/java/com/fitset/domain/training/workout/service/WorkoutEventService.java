package com.fitset.domain.training.workout.service;

import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkoutEventService {

    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final WorkoutRepository workoutRepository;
    private final RoutineRepository routineRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void deleteAllOf(UUID userId) {
        workoutHeartRateRepository.deleteAllByUserId(userId);
        workoutRepository.deleteAllByUserId(userId);
        routineRepository.deleteAllByUserId(userId);
        eventPublisher.publishEvent(new WorkoutChangedEvent(userId));
    }
}
