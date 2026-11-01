package com.fitset.domain.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.FeedListResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.member.UserReachabilityService;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.Workout;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FeedTimelineRepository feedTimelineRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final UserReachabilityService userReachabilityService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(UUID loginUserId, int page, int limit) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        TimelinePlan plan = prepareTimeline(loginUserId, pageQuery);
        List<UUID> authorIds = timelineAuthorIdsOf(loginUserId);
        Slice<UUID> feedIds = timelineFeedIdPageOf(loginUserId, authorIds, pageQuery, plan);
        List<Feed> feeds = feedsOnTimelineOf(loginUserId, authorIds, feedIds.getContent());

        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIdsOf(feeds));

        List<UUID> visibleFeedIds = feedIdsOf(feeds);
        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(visibleFeedIds);
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(visibleFeedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, visibleFeedIds);

        return FeedListResponse.of(
                loginUserId,
                feeds,
                workouts,
                exerciseMuscles,
                muscles,
                authors,
                likeCounts,
                commentCounts,
                likedFeedIds,
                feedIds.hasNext());
    }

    @Transactional(readOnly = true)
    public FeedListResponse getUserFeeds(UUID loginUserId, UUID userId, int page, int limit) {
        UserProfile author = userReachabilityService.getReachableProfile(loginUserId, userId);

        Slice<Feed> feeds = feedRepository.findPageByUserId(
                userId, visibilitiesOf(loginUserId, userId), getPageRequest(page, limit));

        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds.getContent()));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UUID> feedIds = feedIdsOf(feeds);
        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds);

        return FeedListResponse.of(
                loginUserId,
                feeds.getContent(),
                workouts,
                exerciseMuscles,
                muscles,
                List.of(author),
                likeCounts,
                commentCounts,
                likedFeedIds,
                feeds.hasNext());
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedVisibilityService.getVisibleFeed(loginUserId, feedId);

        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, loginUserId));
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        feedRepository.verifyExistsById(feedId);

        feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId);
    }

    private List<UUID> timelineAuthorIdsOf(UUID loginUserId) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        return Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
    }

    private TimelinePlan prepareTimeline(UUID loginUserId, PageQuery pageQuery) {
        if (pageQuery.offset() + pageQuery.limit() >= FeedTimelineRepository.CAPACITY) {
            return TimelinePlan.DATABASE;
        }
        try {
            if (feedTimelineRepository.isReady(loginUserId)) {
                return TimelinePlan.REDIS;
            }
            return TimelinePlan.rebuild(feedTimelineRepository.startRebuild(loginUserId));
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
        List<UUID> feedIds = feedTimelineRepository.findFeedIds(loginUserId, pageQuery.offset(), pageQuery.limit() + 1);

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
                PageRequest.of(0, FeedTimelineRepository.CAPACITY));
        return feedTimelineRepository.finishRebuild(loginUserId, rebuildToken, entries);
    }

    private List<Feed> feedsOnTimelineOf(UUID loginUserId, List<UUID> authorIds, List<UUID> timelineFeedIds) {
        Set<UUID> authorIdSet = Set.copyOf(authorIds);
        return feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(timelineFeedIds).stream()
                .filter(feed -> feed.isOnTimelineOf(loginUserId, authorIdSet))
                .toList();
    }

    private List<FeedVisibility> visibilitiesOf(UUID loginUserId, UUID userId) {
        boolean mine = userId.equals(loginUserId);
        return FeedVisibility.visibleTo(mine);
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> feedIdsOf(Slice<Feed> feeds) {
        return feedIdsOf(feeds.getContent());
    }

    private List<UUID> feedIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getId).toList();
    }

    private List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private Set<UUID> authorIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getUserId).collect(toUnmodifiableSet());
    }

    private record TimelinePlan(@Nullable String rebuildToken, boolean fromRedis) {

        static final TimelinePlan REDIS = new TimelinePlan(null, true);
        static final TimelinePlan DATABASE = new TimelinePlan(null, false);

        static TimelinePlan rebuild(String rebuildToken) {
            return new TimelinePlan(rebuildToken, true);
        }
    }
}
