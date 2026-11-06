package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedFanOutOutbox;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.WorkoutDeletedEvent;
import com.fitset.domain.training.workout.domain.WorkoutRecordedEvent;
import com.fitset.domain.training.workout.domain.WorkoutUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedWorkoutEventService {

    private final FeedRepository feedRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedWriter feedWriter;
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    @Transactional
    public void createFeed(WorkoutRecordedEvent event) {
        Feed feed = feedRepository.save(Feed.of(event.workout(), event.share()));
        feedFanOutOutboxRepository.save(new FeedFanOutOutbox(feed.getId()));
        eventPublisher.publishEvent(new FeedCreatedEvent(feed.getId()));
    }

    @EventListener
    @Transactional
    public void notifyFeedChanged(WorkoutUpdatedEvent event) {
        feedRepository.findByWorkoutId(event.workoutId())
                .ifPresent(feed -> eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId())));
    }

    @EventListener
    @Transactional
    public void deleteFeed(WorkoutDeletedEvent event) {
        feedRepository.findByWorkoutId(event.workoutId()).ifPresent(feedWriter::delete);
    }
}
