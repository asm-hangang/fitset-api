package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedAuthors;
import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedQueryService {

    private final FeedService feedService;
    private final FeedTimelineService feedTimelineService;
    private final FeedCardService feedCardService;
    private final FeedAuthorService feedAuthorService;
    private final FeedReactionCountService feedReactionCountService;
    private final FeedLikeService feedLikeService;
    private final FeedCardQueryService feedCardQueryService;
    private final ProfileService profileService;

    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        HomeTimelineSlice timeline = feedTimelineService.readHomeTimeline(loginUserId, pageQuery);
        FeedCards cards = readTimelineCards(loginUserId, timeline);
        FeedAuthors authors = readFeedAuthors(cards.authorIds());

        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(cards.feedIds());
        List<UUID> likedFeedIds = feedLikeService.findFeedIdsLikedBy(loginUserId, cards.feedIds());

        return FeedListResponse.of(
                loginUserId, cards.values(), authors.values(), reactionCounts, likedFeedIds, timeline.hasNext());
    }

    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        UserProfile author = profileService.getByUserId(userId);
        Slice<UUID> feedIds = feedService.getUserFeedIdPage(loginUserId, userId, pageQuery);
        FeedCards cards = readFeedCards(feedIds.getContent());

        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(cards.feedIds());
        List<UUID> likedFeedIds = feedLikeService.findFeedIdsLikedBy(loginUserId, cards.feedIds());

        return FeedListResponse.of(
                loginUserId,
                cards.values(),
                List.of(FeedAuthor.from(author)),
                reactionCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedService.getVisibleFeed(loginUserId, feedId);

        FeedCards cards = readFeedCards(List.of(feedId));
        FeedAuthors authors = readFeedAuthors(List.of(feed.getUserId()));
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(List.of(feedId));
        boolean likedByMe = feedLikeService.isLikedBy(feedId, loginUserId);

        return FeedDetailResponse.of(
                loginUserId, cards.values().getFirst(), authors.values().getFirst(), reactionCounts, likedByMe);
    }

    private FeedCards readTimelineCards(UUID loginUserId, HomeTimelineSlice timeline) {
        FeedCards timelineCards = readFeedCards(timeline.feedIds());
        if (timeline.hasStaleAuthorIn(timelineCards)) {
            feedTimelineService.resetFollowerTimeline(loginUserId);
        }

        return timeline.cardsVisibleTo(loginUserId, timelineCards);
    }

    private FeedCards readFeedCards(List<UUID> feedIds) {
        FeedCards cachedCards = new FeedCards(feedCardService.findCached(feedIds));
        List<UUID> missingFeedIds = cachedCards.missingIdsAmong(feedIds);
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        FeedCards builtCards = feedCardQueryService.buildFeedCards(missingFeedIds);
        feedCardService.cacheIfAbsent(builtCards.values());

        return cachedCards.mergedInOrderOf(feedIds, builtCards);
    }

    private FeedAuthors readFeedAuthors(List<UUID> userIds) {
        FeedAuthors cachedAuthors = new FeedAuthors(feedAuthorService.findCached(userIds));
        List<UUID> missingUserIds = cachedAuthors.missingIdsAmong(userIds);
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        FeedAuthors loadedAuthors = FeedAuthors.from(profileService.getProfilesByUserIds(missingUserIds));
        feedAuthorService.cacheIfAbsent(loadedAuthors.values());

        return cachedAuthors.mergedWith(loadedAuthors);
    }
}
