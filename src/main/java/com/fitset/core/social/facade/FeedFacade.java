package com.fitset.core.social.facade;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.service.FeedAuthorService;
import com.fitset.core.social.service.FeedCardService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.social.service.FeedTimelineService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedFacade {

    private final FeedService feedService;
    private final FeedTimelineService feedTimelineService;
    private final FeedCardService feedCardService;
    private final FeedAuthorService feedAuthorService;
    private final FeedReactionCountService feedReactionCountService;
    private final FeedLikeService feedLikeService;
    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;

    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        HomeTimelineSlice timeline = feedTimelineService.readHomeTimeline(loginUserId, pageQuery);
        List<FeedCard> cards = readTimelineCards(loginUserId, timeline);
        List<FeedAuthor> authors = readFeedAuthors(authorIdsOf(cards));

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeService.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(loginUserId, cards, authors, reactionCounts, likedFeedIds, timeline.hasNext());
    }

    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        UserProfile author = profileService.getByUserId(userId);
        Slice<UUID> feedIds = feedService.getUserFeedIdPage(loginUserId, userId, pageQuery);
        List<FeedCard> cards = readFeedCards(feedIds.getContent());

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeService.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId, cards, List.of(FeedAuthor.from(author)), reactionCounts, likedFeedIds, feedIds.hasNext());
    }

    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedService.getVisibleFeed(loginUserId, feedId);

        List<FeedCard> cards = readFeedCards(List.of(feedId));
        List<FeedAuthor> authors = readFeedAuthors(List.of(feed.getUserId()));
        FeedReactionCounts reactionCounts = feedReactionCountService.readAll(List.of(feedId));
        boolean likedByMe = feedLikeService.isLikedBy(feedId, loginUserId);

        return FeedDetailResponse.of(loginUserId, cards.getFirst(), authors.getFirst(), reactionCounts, likedByMe);
    }

    public void invalidateCards(Collection<UUID> feedIds) {
        feedCardService.invalidateAll(feedIds);
    }

    public void invalidateAuthor(UUID userId) {
        feedAuthorService.invalidate(userId);
    }

    private List<FeedCard> readTimelineCards(UUID loginUserId, HomeTimelineSlice timeline) {
        List<FeedCard> timelineCards = readFeedCards(timeline.feedIds());
        if (hasStaleAuthor(timelineCards, timeline.authorIds())) {
            feedTimelineService.resetFollowerTimeline(loginUserId);
        }

        return timelineCards.stream()
                .filter(card -> card.isOnTimelineOf(loginUserId, timeline.authorIds()))
                .toList();
    }

    private static boolean hasStaleAuthor(List<FeedCard> cards, Set<UUID> authorIds) {
        return cards.stream().anyMatch(card -> !authorIds.contains(card.userId()));
    }

    private List<FeedCard> readFeedCards(List<UUID> feedIds) {
        List<FeedCard> cachedCards = feedCardService.findCached(feedIds);
        Set<UUID> cachedFeedIds = cachedCards.stream().map(FeedCard::feedId).collect(toUnmodifiableSet());
        List<UUID> missingFeedIds = feedIds.stream()
                .filter(feedId -> !cachedFeedIds.contains(feedId))
                .toList();
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        List<FeedCard> builtCards = buildFeedCards(missingFeedIds);
        feedCardService.cacheIfAbsent(builtCards);

        Map<UUID, FeedCard> cardById =
                Stream.concat(cachedCards.stream(), builtCards.stream()).collect(toMap(FeedCard::feedId, identity()));

        return feedIds.stream().map(cardById::get).filter(Objects::nonNull).toList();
    }

    private List<FeedCard> buildFeedCards(List<UUID> feedIds) {
        List<Feed> feeds = feedService.getFeedsByIds(feedIds);
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        Map<UUID, Workout> workoutById =
                workoutService.getWorkoutsByIds(workoutIds).stream().collect(toMap(Workout::getId, identity()));

        Set<UUID> exerciseIds = workoutById.values().stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return feeds.stream()
                .map(feed -> FeedCard.of(
                        feed, requireNonNull(workoutById.get(feed.getWorkoutId())), exerciseMuscles, muscles))
                .toList();
    }

    private List<FeedAuthor> readFeedAuthors(List<UUID> userIds) {
        List<FeedAuthor> cachedAuthors = feedAuthorService.findCached(userIds);
        Set<UUID> cachedUserIds = cachedAuthors.stream().map(FeedAuthor::userId).collect(toUnmodifiableSet());
        List<UUID> missingUserIds = userIds.stream()
                .filter(userId -> !cachedUserIds.contains(userId))
                .toList();
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        List<FeedAuthor> loadedAuthors = profileService.getProfilesByUserIds(missingUserIds).stream()
                .map(FeedAuthor::from)
                .toList();
        feedAuthorService.cacheIfAbsent(loadedAuthors);

        return Stream.concat(cachedAuthors.stream(), loadedAuthors.stream()).toList();
    }

    private static List<UUID> authorIdsOf(List<FeedCard> cards) {
        return cards.stream().map(FeedCard::userId).distinct().toList();
    }

    private static List<UUID> feedIdsOf(List<FeedCard> cards) {
        return cards.stream().map(FeedCard::feedId).toList();
    }
}
