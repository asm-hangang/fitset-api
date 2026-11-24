package com.fitset.listener;

import com.fitset.domain.training.workout.service.WorkoutService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutEventListener {

    private final WorkoutService workoutService;

    @EventListener
    @Order(UserWithdrawnEvent.TRAINING_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        workoutService.deleteAllOf(event.userId());
    }
}
