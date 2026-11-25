package com.fitset.listener;

import com.fitset.domain.social.feed.FeedService;
import com.fitset.domain.training.workout.WorkoutDeletedEvent;
import com.fitset.domain.training.workout.WorkoutRecordedEvent;
import com.fitset.domain.training.workout.WorkoutUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedWorkoutEventListener {

    private final FeedService feedService;

    @EventListener
    public void createFeed(WorkoutRecordedEvent event) {
        feedService.createFeed(event.workout(), event.share());
    }

    @EventListener
    public void notifyFeedChanged(WorkoutUpdatedEvent event) {
        feedService.notifyFeedChanged(event.workoutId());
    }

    @EventListener
    public void deleteFeed(WorkoutDeletedEvent event) {
        feedService.deleteFeed(event.workoutId());
    }
}
