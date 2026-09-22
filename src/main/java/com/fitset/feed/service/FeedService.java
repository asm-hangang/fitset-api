package com.fitset.feed.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.feed.domain.Feed;
import com.fitset.feed.dto.CreateCommentRequest;
import com.fitset.feed.dto.CreateFeedRequest;
import com.fitset.feed.dto.FeedDetailResponse;
import com.fitset.feed.dto.FeedSummaryResponse;
import com.fitset.feed.repository.FeedCommentRepository;
import com.fitset.feed.repository.FeedRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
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
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;

    public PaginationResponse<FeedSummaryResponse> getFeeds(UUID loginUserId, int page, int limit) {
        Slice<Feed> found = feedRepository.findPage(PageQuery.of(page, limit).toPageRequest());
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(found.getContent().stream()
                .flatMap(feed -> feed.participantUserIds().stream())
                .collect(toUnmodifiableSet()));

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(found.getContent(), participants, loginUserId), found.hasNext());
    }

    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed found = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(found.participantUserIds());

        return FeedDetailResponse.of(found, participants, loginUserId);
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

        feedRepository.delete(feed);
    }

    @Transactional
    public UUID createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        return feedCommentRepository.save(request.addTo(feed, loginUserId)).getId();
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        feed.removeComment(commentId, loginUserId);
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        feed.like(loginUserId);
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        feed.unlike(loginUserId);
    }

    private void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
