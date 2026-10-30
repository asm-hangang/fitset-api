package com.fitset.api.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.feed.dto.FeedListResponse;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final FeedVisibilityService feedVisibilityService;
    private final UserReachabilityService userReachabilityService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(UUID loginUserId, int page, int limit) {
        List<UUID> authorIds = timelineAuthorIdsOf(loginUserId);
        Slice<UUID> feedIds = feedRepository.findTimelineIdPage(
                loginUserId, authorIds, FeedVisibility.visibleTo(false), getPageRequest(page, limit));
        List<Feed> feeds = feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds.getContent());

        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIdsOf(feeds));

        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds.getContent());
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds.getContent());
        List<UUID> likedFeedIds = feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds.getContent());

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

    private List<FeedVisibility> visibilitiesOf(UUID loginUserId, UUID userId) {
        boolean mine = userId.equals(loginUserId);
        return FeedVisibility.visibleTo(mine);
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> feedIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getId).toList();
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
}
