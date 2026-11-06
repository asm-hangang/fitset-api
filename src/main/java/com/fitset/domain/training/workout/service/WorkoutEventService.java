package com.fitset.domain.training.workout.service;

import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkoutEventService {

    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final WorkoutRepository workoutRepository;
    private final RoutineRepository routineRepository;
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    @Order(UserWithdrawnEvent.TRAINING_ORDER)
    @Transactional
    public void deleteAllOf(UserWithdrawnEvent event) {
        workoutHeartRateRepository.deleteAllByUserId(event.userId());
        workoutRepository.deleteAllByUserId(event.userId());
        routineRepository.deleteAllByUserId(event.userId());
        eventPublisher.publishEvent(new WorkoutChangedEvent(event.userId()));
    }
}
