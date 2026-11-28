package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelinePage;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final BlockRepository blockRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final HomeTimelineReader homeTimelineReader;
    private final FeedCardReader feedCardReader;
    private final FeedAuthorReader feedAuthorReader;
    private final FeedReactionCountReader feedReactionCountReader;
    private final FeedRemover feedRemover;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        HomeTimelinePage timeline = homeTimelineReader.read(loginUserId, pageQuery);
        List<FeedCard> cards = timeline.cards();

        List<UUID> cardAuthorIds = cards.stream().map(FeedCard::userId).distinct().toList();
        List<FeedAuthor> authors = feedAuthorReader.readAll(cardAuthorIds);

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountReader.readAll(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId,
                cards,
                authors,
                reactionCounts,
                likedFeedIds,
                timeline.hasNext());
    }

    @Transactional(readOnly = true)
    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        UserProfile author = userProfileRepository.getByUserId(userId);
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        Slice<UUID> feedIds = feedRepository.findIdPageByUserId(
                userId, FeedVisibility.visibleTo(userId.equals(loginUserId)), pageQuery.toPageRequest());
        List<FeedCard> cards = feedCardReader.readAll(feedIds.getContent());

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountReader.readAll(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId,
                cards,
                List.of(FeedAuthor.from(author)),
                reactionCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    @Transactional(readOnly = true)
    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        List<FeedCard> cards = feedCardReader.readAll(List.of(feedId));
        List<FeedAuthor> authors = feedAuthorReader.readAll(List.of(feed.getUserId()));
        FeedReactionCounts reactionCounts = feedReactionCountReader.readAll(List.of(feedId));
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId);

        return FeedDetailResponse.of(loginUserId, cards.getFirst(), authors.getFirst(), reactionCounts, likedByMe);
    }

    @Transactional
    public void createFeed(Workout workout, WorkoutShare share) {
        Feed feed = feedRepository.save(Feed.of(workout, share));
        feedFanOutOutboxRepository.save(new FeedFanOutOutbox(feed.getId()));
        eventPublisher.publishEvent(new FeedCreatedEvent(feed.getId()));
    }

    @Transactional
    public void notifyFeedChanged(UUID workoutId) {
        feedRepository.findByWorkoutId(workoutId)
                .ifPresent(feed -> eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId())));
    }

    @Transactional
    public void deleteFeed(UUID workoutId) {
        feedRepository.findByWorkoutId(workoutId).ifPresent(feedRemover::remove);
    }

    public void invalidateCards(Collection<UUID> feedIds) {
        feedCardReader.invalidateAll(feedIds);
    }

    public void invalidateAuthor(UUID userId) {
        feedAuthorReader.invalidate(userId);
    }

    private static List<UUID> feedIdsOf(List<FeedCard> cards) {
        return cards.stream().map(FeedCard::feedId).toList();
    }
}
