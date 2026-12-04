package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.global.common.PageQuery;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Slice<UUID> getUserFeedIdPage(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        return feedRepository.findIdPageByUserId(
                userId, FeedVisibility.visibleTo(userId.equals(loginUserId)), pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public Feed getVisibleFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return feed;
    }

    @Transactional(readOnly = true)
    public @Nullable Feed getVisibleFeedForWorkout(Workout workout, UUID loginUserId) {
        Feed feed = feedRepository.findByWorkoutId(workout.getId()).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return null;
        }

        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
        return feed;
    }

    @Transactional(readOnly = true)
    public Feed getById(UUID feedId) {
        return feedRepository.getById(feedId);
    }

    @Transactional(readOnly = true)
    public @Nullable Feed findById(UUID feedId) {
        return feedRepository.findById(feedId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Feed> getFeedsByIds(Collection<UUID> feedIds) {
        return feedRepository.findAllByIdIn(feedIds);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return feedRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByUserId(UUID userId) {
        return feedRepository.countByUserId(userId);
    }

    @Transactional
    public void createFeed(Workout workout, WorkoutShare share) {
        Feed feed = feedRepository.save(Feed.of(workout, share));
        feedFanOutOutboxRepository.save(new FeedFanOutOutbox(feed.getId()));
        eventPublisher.publishEvent(new FeedCreatedEvent(feed.getId()));
    }

    @Transactional
    public void notifyFeedChanged(UUID workoutId) {
        feedRepository
                .findByWorkoutId(workoutId)
                .ifPresent(feed -> eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId())));
    }

    @Transactional
    public void deleteFeed(UUID workoutId) {
        feedRepository.findByWorkoutId(workoutId).ifPresent(this::removeFeed);
    }

    @Transactional
    public void deleteFeedById(UUID feedId) {
        removeFeed(feedRepository.getById(feedId));
    }

    @Transactional
    public void deleteFeedIfPresent(UUID feedId) {
        feedRepository.findById(feedId).ifPresent(this::removeFeed);
    }

    private void removeFeed(Feed feed) {
        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }
}
