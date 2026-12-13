package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedAuthors;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.dto.FeedResponse;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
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

    private final ProfileService profileService;

    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        HomeTimelineSlice timeline = feedTimelineService.readHomeTimeline(loginUserId, pageQuery);
        FeedCards cards = readTimelineCards(loginUserId, timeline);
        FeedAuthors authors = feedAuthorService.getAuthors(cards.authorIds());

        return toFeedPage(loginUserId, cards, authors.values(), timeline.hasNext());
    }

    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        UserProfile author = profileService.getByUserId(userId);
        Slice<UUID> feedIds = feedService.getUserFeedIdPage(loginUserId, userId, pageQuery);
        FeedCards cards = feedCardService.getCards(feedIds.getContent());

        return toFeedPage(loginUserId, cards, List.of(FeedAuthor.from(author)), feedIds.hasNext());
    }

    public FeedResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedService.getVisibleFeed(loginUserId, feedId);

        FeedCard card = requireCard(feedId);
        FeedAuthor author = requireAuthor(feed.getUserId());
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(List.of(feedId));
        boolean likedByMe = feedLikeService.isLikedBy(feedId, loginUserId);

        return FeedResponse.of(loginUserId, card, author, reactionCounts, likedByMe);
    }

    private FeedCards readTimelineCards(UUID loginUserId, HomeTimelineSlice timeline) {
        FeedCards timelineCards = feedCardService.getCards(timeline.feedIds());
        if (timeline.hasStaleAuthorIn(timelineCards)) {
            feedTimelineService.resetFollowerTimeline(loginUserId);
        }

        return timeline.cardsVisibleTo(loginUserId, timelineCards);
    }

    private FeedListResponse toFeedPage(UUID loginUserId, FeedCards cards, List<FeedAuthor> authors, boolean hasNext) {
        List<UUID> feedIds = cards.feedIds();
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(feedIds);
        List<UUID> likedFeedIds = feedLikeService.findFeedIdsLikedBy(loginUserId, feedIds);
        return FeedListResponse.of(loginUserId, cards.values(), authors, reactionCounts, likedFeedIds, hasNext);
    }

    private FeedCard requireCard(UUID feedId) {
        return feedCardService
                .findCard(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private FeedAuthor requireAuthor(UUID userId) {
        return feedAuthorService
                .findAuthor(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }
}
