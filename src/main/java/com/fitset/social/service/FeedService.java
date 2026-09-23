package com.fitset.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedLike;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.social.dto.FeedDetailResponse;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;

    public PaginationResponse<FeedSummaryResponse> getFeeds(UUID loginUserId, int page, int limit) {
        Slice<Feed> found = feedRepository.findPage(PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(
                found.getContent().stream().map(Feed::getUserId).collect(toUnmodifiableSet()));

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        found.getContent(),
                        authors,
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds)),
                found.hasNext());
    }

    public PaginationResponse<FeedSummaryResponse> getUserFeeds(UUID loginUserId, UUID userId, int page, int limit) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        Slice<Feed> found = feedRepository.findPageByUserId(userId, PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(List.of(userId)),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds)),
                found.hasNext());
    }

    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed found = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feedId);
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(
                Stream.concat(Stream.of(found.getUserId()), comments.stream().map(FeedComment::getUserId))
                        .collect(toUnmodifiableSet()));

        return FeedDetailResponse.of(
                found,
                comments,
                participants,
                feedLikeRepository.countByFeedId(feedId),
                feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId));
    }

    @Transactional
    public UUID createFeed(UUID loginUserId, CreateFeedRequest request) {
        verifyProfileExists(loginUserId);
        Workout workout = workoutRepository.findById(request.workoutId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        if (feedRepository.existsByWorkoutId(workout.getId())) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_ALREADY_EXISTS);
        }
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<Muscle> muscles = muscleRepository.findAllByIdIn(
                exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet()));

        return feedRepository.save(request.toFeed(workout, exerciseMuscles, muscles)).getId();
    }

    @Transactional
    public void deleteFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyOwner(loginUserId);

        feedCommentRepository.deleteAllByFeedId(feedId);
        feedLikeRepository.deleteAllByFeedId(feedId);
        feedRepository.delete(feed);
    }

    @Transactional
    public UUID createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        verifyProfileExists(loginUserId);
        if (!feedRepository.existsById(feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }

        return feedCommentRepository.save(request.toComment(feedId, loginUserId)).getId();
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(commentId, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(loginUserId, feed);

        feedCommentRepository.delete(comment);
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        verifyProfileExists(loginUserId);
        if (!feedRepository.existsById(feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        if (!feedRepository.existsById(feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }

        feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId);
    }

    private void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
