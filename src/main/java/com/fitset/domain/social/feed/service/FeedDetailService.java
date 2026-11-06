package com.fitset.domain.social.feed.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.member.UserReachabilityReader;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.training.workout.service.WorkoutDetailReader;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedDetailService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FeedReactionCountReader feedReactionCountReader;
    private final UserReachabilityReader userReachabilityReader;
    private final WorkoutDetailReader workoutDetailReader;

    @Transactional(readOnly = true)
    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
        } else {
            boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
            feed.verifyVisibleTo(loginUserId, blocked);
        }

        boolean weightHidden = feed != null && feed.isWeightHiddenFrom(loginUserId);
        boolean heartRateHidden = feed != null && feed.isHeartRateHiddenFrom(loginUserId);

        return workoutDetailReader.read(workout, weightHidden, heartRateHidden, feedOf(feed, workout, loginUserId), loginUserId);
    }

    private WorkoutDetailResponse.@Nullable FeedResponse feedOf(
            @Nullable Feed feed,
            Workout workout,
            UUID loginUserId
    ) {
        if (feed == null) {
            return null;
        }
        List<UUID> unreachableUserIds = userReachabilityReader.readUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        Set<UUID> participantIds = Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = feedReactionCountReader.read(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(feed, workout, exerciseMuscles, muscles, comments, participants,
                likeCount, likedByMe, commentLikeCounts, likedCommentIds);
    }
}
