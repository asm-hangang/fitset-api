package com.fitset.core.social.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedAuthors;
import com.fitset.core.social.domain.FeedCards;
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
import java.util.Set;
import java.util.UUID;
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

    public void invalidateCards(Collection<UUID> feedIds) {
        feedCardService.invalidateAll(feedIds);
    }

    public void invalidateAuthor(UUID userId) {
        feedAuthorService.invalidate(userId);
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
        FeedCards builtCards = buildFeedCards(missingFeedIds);
        feedCardService.cacheIfAbsent(builtCards.values());

        return cachedCards.mergedInOrderOf(feedIds, builtCards);
    }

    private FeedCards buildFeedCards(List<UUID> feedIds) {
        List<Feed> feeds = feedService.getFeedsByIds(feedIds);
        List<Workout> workouts = workoutService.getWorkoutsByIds(workoutIdsOf(feeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return FeedCards.of(feeds, workouts, exerciseMuscles, muscles);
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

    private static List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private static Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
