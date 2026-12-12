package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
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
        verifyNotBlockedBetween(loginUserId, userId);

        return feedRepository.findIdPageByUserId(
                userId, FeedVisibility.visibleTo(userId.equals(loginUserId)), pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public Feed getVisibleFeed(UUID loginUserId, UUID feedId) {
        Feed feed = requireFeed(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return feed;
    }

    @Transactional(readOnly = true)
    public SharedWorkout getSharedWorkout(Workout workout, UUID loginUserId) {
        Feed feed = feedRepository.findByWorkoutId(workout.getId()).orElse(null);
        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());

        SharedWorkout sharedWorkout = new SharedWorkout(workout, feed);
        sharedWorkout.verifyVisibleTo(loginUserId, blocked);

        return sharedWorkout;
    }

    @Transactional(readOnly = true)
    public @Nullable Feed findById(UUID feedId) {
        return feedRepository.findById(feedId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Feed> getFeedsByIds(Collection<UUID> feedIds) {
        return feedRepository.findAllByIdIn(feedIds);
    }

    @Transactional
    public void createFeed(Workout workout, String title, WorkoutShare share) {
        Feed feed = feedRepository.save(Feed.of(workout, title, share));
        feedFanOutOutboxRepository.save(new FeedFanOutOutbox(feed.getId()));
        eventPublisher.publishEvent(new FeedCreatedEvent(feed.getId()));
    }

    @Transactional
    public void retitleFeed(UUID workoutId, String title) {
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            return;
        }

        feed.retitle(title);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    @Transactional
    public void deleteFeed(UUID workoutId) {
        feedRepository.findByWorkoutId(workoutId).ifPresent(this::removeFeed);
    }

    @Transactional
    public void deleteReportedFeed(UUID feedId) {
        feedRepository.findById(feedId).ifPresent(this::removeFeed);
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        List<UUID> feedIds = feedRepository.findIdsByUserId(userId);
        List<FeedReactionChangedEvent> withdrawnReactions = withdrawnReactionEventsOf(userId);

        feedCommentLikeRepository.deleteAllInvolvingUser(userId);
        feedCommentRepository.deleteAllInvolvingUser(userId);
        feedLikeRepository.deleteAllInvolvingUser(userId);
        feedRepository.deleteAllByUserId(userId);

        eventPublisher.publishEvent(new FeedChangedEvent(feedIds));
        withdrawnReactions.forEach(eventPublisher::publishEvent);
    }

    @Transactional
    public void removeFeed(Feed feed) {
        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    private List<FeedReactionChangedEvent> withdrawnReactionEventsOf(UUID userId) {
        return Stream.concat(
                        feedLikeRepository.findFeedIdsLikedBy(userId).stream().map(FeedReactionChangedEvent::unliked),
                        feedCommentRepository.countAllByUserIdGroupByFeedId(userId).stream()
                                .map(count -> FeedReactionChangedEvent.commentsRemoved(count.feedId(), count.count())))
                .toList();
    }

    private Feed requireFeed(UUID id) {
        return feedRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private void verifyNotBlockedBetween(UUID userId, UUID otherUserId) {
        if (blockRepository.existsBetween(userId, otherUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
