package com.fitset.core.social.listener;

import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.event.WorkoutDeletedEvent;
import com.fitset.core.training.event.WorkoutRecordedEvent;
import com.fitset.core.training.event.WorkoutUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedWorkoutEventListener {

    private final FeedService feedService;

    @EventListener
    public void createFeed(WorkoutRecordedEvent event) {
        feedService.createFeed(event.workout(), event.title(), event.share());
    }

    @EventListener
    public void updateFeedTitle(WorkoutUpdatedEvent event) {
        feedService.updateTitleByWorkoutId(event.workoutId(), event.title());
    }

    @EventListener
    public void deleteWorkoutFeed(WorkoutDeletedEvent event) {
        feedService.deleteByWorkoutId(event.workoutId());
    }
}
