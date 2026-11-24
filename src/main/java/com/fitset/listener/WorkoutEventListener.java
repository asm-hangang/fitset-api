package com.fitset.listener;

import com.fitset.domain.training.workout.service.WorkoutEventService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutEventListener {

    private final WorkoutEventService workoutEventService;

    @EventListener
    @Order(UserWithdrawnEvent.TRAINING_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        workoutEventService.deleteAllOf(event.userId());
    }
}
