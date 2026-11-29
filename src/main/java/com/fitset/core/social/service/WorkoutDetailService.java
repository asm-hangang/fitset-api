package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutHeartRate;
import com.fitset.core.training.repository.WorkoutExerciseSetRepository;
import com.fitset.core.training.repository.WorkoutHeartRateRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.UserProfileRepository;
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
        Feed feed = visibleFeedOf(workout, loginUserId);
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        List<UUID> personalRecordIds = workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(
                workout.getUserId(), workout.exerciseIds());

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeightOf(workout),
                heartRateOf(workout, feed, loginUserId),
                feed == null ? null : feedOf(feed, workout, loginUserId),
                feed != null && feed.isWeightHiddenFrom(loginUserId),
                loginUserId);
    }

    @Transactional(readOnly = true)
    public WorkoutDetailV2Response getWorkoutV2(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        Feed feed = visibleFeedOf(workout, loginUserId);
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        List<UUID> personalRecordIds = workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(
                workout.getUserId(), workout.exerciseIds());

        return WorkoutDetailV2Response.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeightOf(workout),
                heartRateOf(workout, feed, loginUserId),
                feed == null ? null : feed.getId(),
                feed != null && feed.isWeightHiddenFrom(loginUserId),
                loginUserId);
    }

    private @Nullable Feed visibleFeedOf(Workout workout, UUID loginUserId) {
        Feed feed = feedRepository.findByWorkoutId(workout.getId()).orElse(null);
        if (feed == null) {
            workout.verifyOwner(loginUserId);
            return null;
        }

        boolean blocked = blockRepository.existsBetween(loginUserId, workout.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
        return feed;
    }

    private @Nullable BigDecimal bodyWeightOf(Workout workout) {
        return bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                        workout.getUserId(), workout.getStartedAt())
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(workout.getUserId()))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
    }

    private @Nullable WorkoutHeartRate heartRateOf(Workout workout, @Nullable Feed feed, UUID loginUserId) {
        if (feed != null && feed.isHeartRateHiddenFrom(loginUserId)) {
            return null;
        }
        return workoutHeartRateRepository.findByWorkoutId(workout.getId()).orElse(null);
    }

    private WorkoutDetailResponse.FeedResponse feedOf(Feed feed, Workout workout, UUID loginUserId) {
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feed.getId(), unreachableUserIds);
        Set<UUID> participantIds = Stream.concat(
                        Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        long likeCount = feedReactionCountReader.readAll(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeRepository.existsByFeedIdAndUserId(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feed.getId());
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feed.getId(), loginUserId);

        return WorkoutDetailResponse.FeedResponse.of(
                feed,
                workout,
                exerciseMuscles,
                muscles,
                comments,
                participants,
                likeCount,
                likedByMe,
                commentLikeCounts,
                likedCommentIds);
    }
}
