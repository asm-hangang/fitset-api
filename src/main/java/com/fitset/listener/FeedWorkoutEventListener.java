package com.fitset.listener;

import com.fitset.domain.social.feed.service.FeedWorkoutEventService;
import com.fitset.domain.training.workout.domain.WorkoutDeletedEvent;
import com.fitset.domain.training.workout.domain.WorkoutRecordedEvent;
import com.fitset.domain.training.workout.domain.WorkoutUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedWorkoutEventListener {

    private final FeedWorkoutEventService feedWorkoutEventService;

    @EventListener
    public void createFeed(WorkoutRecordedEvent event) {
        feedWorkoutEventService.createFeed(event.workout(), event.share());
    }

    @EventListener
    public void notifyFeedChanged(WorkoutUpdatedEvent event) {
        feedWorkoutEventService.notifyFeedChanged(event.workoutId());
    }

    @EventListener
    public void deleteFeed(WorkoutDeletedEvent event) {
        feedWorkoutEventService.deleteFeed(event.workoutId());
    }
}
