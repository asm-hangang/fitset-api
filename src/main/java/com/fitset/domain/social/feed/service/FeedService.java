package com.fitset.domain.social.feed.service;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.FeedListResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedAuthor;
import com.fitset.domain.social.feed.domain.FeedCard;
import com.fitset.domain.social.feed.domain.FeedReactionCounts;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.domain.social.feed.repository.FeedAuthorRedisRepository;
import com.fitset.domain.social.feed.repository.FeedCardRedisRepository;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.repository.FeedTimelineRedisRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.member.UserReachabilityReader;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FeedTimelineRedisRepository feedTimelineRedisRepository;
    private final FeedCardRedisRepository feedCardRedisRepository;
    private final FeedAuthorRedisRepository feedAuthorRedisRepository;
    private final FeedReactionCountReader feedReactionCountReader;
    private final UserReachabilityReader userReachabilityReader;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        TimelinePlan plan = prepareTimeline(loginUserId, pageQuery);

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds = Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
        Slice<UUID> feedIds = timelineFeedIdPageOf(loginUserId, authorIds, pageQuery, plan);

        Set<UUID> existingIds = Set.copyOf(feedRepository.findIdsByIdIn(feedIds.getContent()));
        List<UUID> existingFeedIds = feedIds.getContent().stream().filter(existingIds::contains).toList();

        Set<UUID> authorIdSet = Set.copyOf(authorIds);
        List<FeedCard> cards = feedCardsOf(existingFeedIds).stream()
                .filter(card -> card.isOnTimelineOf(loginUserId, authorIdSet))
                .toList();

        List<UUID> cardAuthorIds = cards.stream().map(FeedCard::userId).distinct().toList();
        List<FeedAuthor> authors = feedAuthorsOf(cardAuthorIds);

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountReader.read(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId,
                cards,
                authors,
                reactionCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    @Transactional(readOnly = true)
    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        UserProfile author = userReachabilityReader.readReachableProfile(loginUserId, userId);

        Slice<UUID> feedIds = feedRepository.findIdPageByUserId(
                userId, FeedVisibility.visibleTo(userId.equals(loginUserId)), pageQuery.toPageRequest());
        List<FeedCard> cards = feedCardsOf(feedIds.getContent());

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = feedReactionCountReader.read(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId,
                cards,
                List.of(FeedAuthor.from(author)),
                reactionCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    private TimelinePlan prepareTimeline(UUID loginUserId, PageQuery pageQuery) {
        if (pageQuery.offset() + pageQuery.limit() >= FeedTimelineRedisRepository.CAPACITY) {
            return TimelinePlan.DATABASE;
        }
        try {
            if (feedTimelineRedisRepository.isReady(loginUserId)) {
                return TimelinePlan.REDIS;
            }
            return TimelinePlan.rebuild(feedTimelineRedisRepository.startRebuild(loginUserId));
        } catch (DataAccessException e) {
            log.warn("홈 타임라인 Redis 를 쓸 수 없어 DB 로 조회한다: {}", e.getMessage());
            return TimelinePlan.DATABASE;
        }
    }

    private Slice<UUID> timelineFeedIdPageOf(
            UUID loginUserId,
            List<UUID> authorIds,
            PageQuery pageQuery,
            TimelinePlan plan
    ) {
        if (!plan.fromRedis() || !rebuildIfPlanned(loginUserId, authorIds, plan)) {
            return feedRepository.findTimelineIdPage(
                    loginUserId, authorIds, FeedVisibility.visibleTo(false), pageQuery.toPageRequest());
        }
        List<UUID> feedIds = feedTimelineRedisRepository.findFeedIds(loginUserId, pageQuery.offset(), pageQuery.limit() + 1);

        return new SliceImpl<>(
                feedIds.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                feedIds.size() > pageQuery.limit());
    }

    private boolean rebuildIfPlanned(UUID loginUserId, List<UUID> authorIds, TimelinePlan plan) {
        String rebuildToken = plan.rebuildToken();
        if (rebuildToken == null) {
            return true;
        }
        List<TimelineEntry> entries = feedRepository.findTimelineEntries(
                loginUserId, authorIds, FeedVisibility.visibleTo(false),
                PageRequest.of(0, FeedTimelineRedisRepository.CAPACITY));
        return feedTimelineRedisRepository.finishRebuild(loginUserId, rebuildToken, entries);
    }

    private List<FeedCard> feedCardsOf(List<UUID> feedIds) {
        List<FeedCard> cachedCards = feedCardRedisRepository.findAllByFeedIdIn(feedIds);
        List<UUID> missingFeedIds = missingIdsOf(feedIds, idsOf(cachedCards, FeedCard::feedId));
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        List<FeedCard> builtCards = buildFeedCards(missingFeedIds);
        feedCardRedisRepository.saveAllIfAbsent(builtCards);

        Map<UUID, FeedCard> cardById = Stream.concat(cachedCards.stream(), builtCards.stream())
                .collect(toMap(FeedCard::feedId, identity()));

        return feedIds.stream().map(cardById::get).filter(Objects::nonNull).toList();
    }

    private List<FeedCard> buildFeedCards(List<UUID> feedIds) {
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        Map<UUID, Workout> workoutById = workoutRepository.findAllByIdIn(workoutIds).stream()
                .collect(toMap(Workout::getId, identity()));

        Set<UUID> exerciseIds = workoutById.values().stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return feeds.stream()
                .map(feed -> FeedCard.of(feed, requireNonNull(workoutById.get(feed.getWorkoutId())), exerciseMuscles, muscles))
                .toList();
    }

    private List<FeedAuthor> feedAuthorsOf(List<UUID> userIds) {
        List<FeedAuthor> cachedAuthors = feedAuthorRedisRepository.findAllByUserIdIn(userIds);
        List<UUID> missingUserIds = missingIdsOf(userIds, idsOf(cachedAuthors, FeedAuthor::userId));
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        List<FeedAuthor> loadedAuthors = userProfileRepository.findAllByUserIdIn(missingUserIds).stream()
                .map(FeedAuthor::from)
                .toList();
        feedAuthorRedisRepository.saveAllIfAbsent(loadedAuthors);

        return Stream.concat(cachedAuthors.stream(), loadedAuthors.stream()).toList();
    }

    private static <T> Set<UUID> idsOf(List<T> values, Function<T, UUID> idOf) {
        return values.stream().map(idOf).collect(toUnmodifiableSet());
    }

    private static List<UUID> missingIdsOf(List<UUID> ids, Set<UUID> foundIds) {
        return ids.stream().filter(id -> !foundIds.contains(id)).toList();
    }

    private List<UUID> feedIdsOf(List<FeedCard> cards) {
        return cards.stream().map(FeedCard::feedId).toList();
    }

    private record TimelinePlan(@Nullable String rebuildToken, boolean fromRedis) {

        static final TimelinePlan REDIS = new TimelinePlan(null, true);
        static final TimelinePlan DATABASE = new TimelinePlan(null, false);

        static TimelinePlan rebuild(String rebuildToken) {
            return new TimelinePlan(rebuildToken, true);
        }
    }
}
