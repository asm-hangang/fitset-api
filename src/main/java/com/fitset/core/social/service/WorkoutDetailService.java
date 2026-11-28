package com.fitset.domain.social.feed.detail;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.api.dto.WorkoutDetailV2Response;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.MuscleCategory;
import com.fitset.domain.exercise.MuscleCategoryRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.feed.like.FeedLikeRepository;
import com.fitset.domain.social.feed.reaction.FeedReactionCountReader;
import com.fitset.domain.training.workout.Workout;
import com.fitset.domain.training.workout.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.WorkoutHeartRate;
import com.fitset.domain.training.workout.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import java.math.BigDecimal;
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
public class WorkoutDetailService {

    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedReactionCountReader feedReactionCountReader;
    private final BlockRepository blockRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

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

    @Transactional(readOnly = true)
    public WorkoutDetailV2Response getWorkoutV2(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = feedRepository.findByWorkoutId(workoutId).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return workoutDetailV2Of(workout, false, false, null, loginUserId);
        }

        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return workoutDetailV2Of(
                workout,
                feed.isWeightHiddenFrom(loginUserId),
                feed.isHeartRateHiddenFrom(loginUserId),
                feed.getId(),
                loginUserId);
    }

    private WorkoutDetailResponse.FeedResponse feedOf(Feed feed, Workout workout, UUID loginUserId) {
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        Set<UUID> participantIds = Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = feedReactionCountReader.readAll(List.of(feed.getId())).likeCountOf(feed.getId());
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

        List<UUID> personalRecordIds = workoutExerciseSetRepository
                .findPersonalRecordIdsByUserIdAndExerciseIdIn(workout.getUserId(), workout.exerciseIds());

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeight,
                heartRate,
                feed,
                weightHidden,
                loginUserId);
    }

    private WorkoutDetailV2Response workoutDetailV2Of(
            Workout workout,
            boolean weightHidden,
            boolean heartRateHidden,
            @Nullable UUID feedId,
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

        List<UUID> personalRecordIds = workoutExerciseSetRepository
                .findPersonalRecordIdsByUserIdAndExerciseIdIn(workout.getUserId(), workout.exerciseIds());

        return WorkoutDetailV2Response.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeight,
                heartRate,
                feedId,
                weightHidden,
                loginUserId);
    }
}
