package com.fitset.domain.social.feed;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.FeedListResponse;
import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.MuscleCategory;
import com.fitset.domain.exercise.MuscleCategoryRepository;
import com.fitset.domain.social.block.Block;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.reaction.FeedReaction;
import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.reaction.FeedReactionCount;
import com.fitset.domain.social.feed.reaction.FeedReactionCounts;
import com.fitset.domain.social.feed.reaction.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.timeline.FeedFanOutOutbox;
import com.fitset.domain.social.feed.timeline.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.timeline.FeedTimelineRedisRepository;
import com.fitset.domain.social.feed.timeline.TimelineEntry;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.workout.Workout;
import com.fitset.domain.training.workout.WorkoutExerciseSet;
import com.fitset.domain.training.workout.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.WorkoutHeartRate;
import com.fitset.domain.training.workout.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.WorkoutShare;
import com.fitset.domain.training.workout.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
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
    private final FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;
    private final BlockRepository blockRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final ExerciseRepository exerciseRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(UUID loginUserId, PageQuery pageQuery) {
        TimelineSource source = prepareTimeline(loginUserId, pageQuery);

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds = Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
        Slice<UUID> feedIds = timelineFeedIdPageOf(loginUserId, authorIds, pageQuery, source);

        Set<UUID> existingIds = Set.copyOf(feedRepository.findIdsByIdIn(feedIds.getContent()));
        List<UUID> existingFeedIds = feedIds.getContent().stream().filter(existingIds::contains).toList();

        Set<UUID> authorIdSet = Set.copyOf(authorIds);
        List<FeedCard> cards = feedCardsOf(existingFeedIds).stream()
                .filter(card -> card.isOnTimelineOf(loginUserId, authorIdSet))
                .toList();

        List<UUID> cardAuthorIds = cards.stream().map(FeedCard::userId).distinct().toList();
        List<FeedAuthor> authors = feedAuthorsOf(cardAuthorIds);

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = reactionCountsOf(visibleFeedIds);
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
        UserProfile author = userProfileRepository.getByUserId(userId);
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        Slice<UUID> feedIds = feedRepository.findIdPageByUserId(
                userId, FeedVisibility.visibleTo(userId.equals(loginUserId)), pageQuery.toPageRequest());
        List<FeedCard> cards = feedCardsOf(feedIds.getContent());

        List<UUID> visibleFeedIds = feedIdsOf(cards);
        FeedReactionCounts reactionCounts = reactionCountsOf(visibleFeedIds);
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
    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return workoutDetailOf(workout, false, false, null, loginUserId);
        }

        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        WorkoutDetailResponse.FeedResponse feedResponse = feedOf(feed, workout, loginUserId);

        return workoutDetailOf(
                workout,
                feed.isWeightHiddenFrom(loginUserId),
                feed.isHeartRateHiddenFrom(loginUserId),
                feedResponse,
                loginUserId);
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, loginUserId));
        eventPublisher.publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1));
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        feedRepository.verifyExistsById(feedId);

        if (feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId) > 0) {
            eventPublisher.publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1));
        }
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
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            return;
        }

        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    public void invalidateCards(Collection<UUID> feedIds) {
        feedCardRedisRepository.invalidateAll(feedIds);
    }

    public void invalidateAuthor(UUID userId) {
        feedAuthorRedisRepository.invalidate(userId);
    }

    private TimelineSource prepareTimeline(UUID loginUserId, PageQuery pageQuery) {
        if (pageQuery.offset() + pageQuery.limit() >= FeedTimelineRedisRepository.CAPACITY) {
            return new TimelineSource.Database();
        }
        try {
            if (feedTimelineRedisRepository.isReady(loginUserId)) {
                return new TimelineSource.Redis();
            }
            return new TimelineSource.RedisAfterRebuild(feedTimelineRedisRepository.startRebuild(loginUserId));
        } catch (DataAccessException e) {
            log.warn("홈 타임라인 Redis 를 쓸 수 없어 DB 로 조회한다: {}", e.getMessage());
            return new TimelineSource.Database();
        }
    }

    private Slice<UUID> timelineFeedIdPageOf(
            UUID loginUserId,
            List<UUID> authorIds,
            PageQuery pageQuery,
            TimelineSource source
    ) {
        boolean readableFromRedis = switch (source) {
            case TimelineSource.Redis _ -> true;
            case TimelineSource.RedisAfterRebuild rebuild -> rebuildTimeline(loginUserId, authorIds, rebuild.rebuildToken());
            case TimelineSource.Database _ -> false;
        };
        if (!readableFromRedis) {
            return feedRepository.findTimelineIdPage(
                    loginUserId, authorIds, FeedVisibility.visibleTo(false), pageQuery.toPageRequest());
        }
        List<UUID> feedIds = feedTimelineRedisRepository.findFeedIds(loginUserId, pageQuery.offset(), pageQuery.limit() + 1);

        return new SliceImpl<>(
                feedIds.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                feedIds.size() > pageQuery.limit());
    }

    private boolean rebuildTimeline(UUID loginUserId, List<UUID> authorIds, String rebuildToken) {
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

    private FeedReactionCounts reactionCountsOf(List<UUID> feedIds) {
        List<FeedReactionCount> persistedCounts = feedRepository.findReactionCountsByIdIn(feedIds);
        List<FeedReactionCount> pendingDeltas = feedReactionDeltaRedisRepository.findAllByFeedIdIn(feedIds);

        return FeedReactionCounts.of(persistedCounts, pendingDeltas);
    }

    private WorkoutDetailResponse.FeedResponse feedOf(Feed feed, Workout workout, UUID loginUserId) {
        List<Block> blocks = blockRepository.findAllByBlockerIdOrBlockedId(loginUserId, loginUserId);
        List<UUID> unreachableUserIds = blocks.stream().map(block -> block.counterpartOf(loginUserId)).toList();
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        Set<UUID> participantIds = Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = reactionCountsOf(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(feed, workout, exerciseMuscles, muscles, comments, participants,
                likeCount, likedByMe, commentLikeCounts, likedCommentIds);
    }

    private WorkoutDetailResponse workoutDetailOf(
            Workout workout,
            boolean weightHidden,
            boolean heartRateHidden,
            WorkoutDetailResponse.@Nullable FeedResponse feed,
            UUID loginUserId
    ) {
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());

        BigDecimal bodyWeight = bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);

        WorkoutHeartRate heartRate = heartRateHidden
                ? null
                : workoutHeartRateRepository.findByWorkoutId(workout.getId()).orElse(null);

        List<WorkoutExerciseSet> personalRecords = workout.exerciseIds().stream()
                .map(exerciseId -> workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                workout.getUserId(), exerciseId))
                .flatMap(Optional::stream)
                .toList();

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecords,
                bodyWeight,
                heartRate,
                feed,
                weightHidden,
                loginUserId);
    }

    private static <T> Set<UUID> idsOf(List<T> values, Function<T, UUID> idOf) {
        return values.stream().map(idOf).collect(toUnmodifiableSet());
    }

    private static List<UUID> missingIdsOf(List<UUID> ids, Set<UUID> foundIds) {
        return ids.stream().filter(id -> !foundIds.contains(id)).toList();
    }

    private static List<UUID> feedIdsOf(List<FeedCard> cards) {
        return cards.stream().map(FeedCard::feedId).toList();
    }

    private sealed interface TimelineSource {

        record Redis() implements TimelineSource {
        }

        record RedisAfterRebuild(String rebuildToken) implements TimelineSource {
        }

        record Database() implements TimelineSource {
        }
    }
}
