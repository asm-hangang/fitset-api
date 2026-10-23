package com.fitset.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.admin.dto.AdminCommentResponse;
import com.fitset.admin.dto.AdminFeedResponse;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeedQueryService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;

    public PaginationResponse<FeedSummaryResponse> getFeeds(UUID loginUserId, int page, int limit) {
        List<UUID> authorIds = Stream.concat(
                Stream.of(loginUserId), followRepository.findFolloweeIdsByFollowerId(loginUserId).stream()).toList();
        Slice<UUID> feedIds = feedRepository.findTimelineIdPage(
                loginUserId, authorIds, FeedVisibility.PRIVATE, PageQuery.of(page, limit).toPageRequest());
        List<Feed> feeds = feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds.getContent());
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(
                feeds.stream().map(Feed::getUserId).collect(toUnmodifiableSet()));
        List<Workout> workouts = workoutRepository.findAllByIdIn(
                feeds.stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        loginUserId,
                        feeds,
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleRepository.findAllByExerciseIdIn(exerciseIds),
                        authors,
                        feedLikeRepository.countAllByFeedIdIn(feedIds.getContent()),
                        feedCommentRepository.countAllByFeedIdIn(feedIds.getContent()),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds.getContent())),
                feedIds.hasNext());
    }

    public PaginationResponse<FeedSummaryResponse> getUserFeeds(UUID loginUserId, UUID userId, int page, int limit) {
        if (!userProfileRepository.existsByUserId(userId) || blockRepository.existsBetween(loginUserId, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        List<FeedVisibility> visibilities = FeedVisibility.visibleTo(userId.equals(loginUserId));
        Slice<Feed> found = feedRepository.findPageByUserId(
                userId, visibilities, PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(
                found.getContent().stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        loginUserId,
                        found.getContent(),
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleRepository.findAllByExerciseIdIn(exerciseIds),
                        userProfileRepository.findAllByUserIdIn(List.of(userId)),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds)),
                found.hasNext());
    }

    public PaginationResponse<FollowUserResponse> getLikers(UUID loginUserId, UUID feedId, int page, int limit) {
        Feed found = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        found.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, found.getUserId()));
        Slice<UUID> likerIds = feedLikeRepository.findLikerIdPage(
                feedId, loginUserId, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        likerIds.getContent(),
                        userProfileRepository.findAllByUserIdIn(likerIds.getContent()),
                        followRepository.countFollowersByUserIdIn(likerIds.getContent()),
                        followRepository.findFolloweeIdsFollowedBy(loginUserId, likerIds.getContent())),
                likerIds.hasNext());
    }

    public PaginationResponse<AdminFeedResponse> getLatestFeeds(int page, int limit) {
        Slice<Feed> found = feedRepository.findLatestPage(PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(
                found.getContent().stream().map(Feed::getWorkoutId).toList());
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());

        return new PaginationResponse<>(
                AdminFeedResponse.ofAll(
                        found.getContent(),
                        workouts,
                        exerciseMuscleRepository.findByExerciseIdIn(exerciseIds),
                        muscleRepository.findAllByExerciseIdIn(exerciseIds),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(Feed::getUserId).toList()),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds)),
                found.hasNext());
    }

    public PaginationResponse<AdminCommentResponse> getLatestComments(int page, int limit) {
        Slice<FeedComment> found = feedCommentRepository.findLatestPage(PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                AdminCommentResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(FeedComment::getUserId).toList())),
                found.hasNext());
    }
}
