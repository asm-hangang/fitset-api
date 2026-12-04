package com.fitset.core.training.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutHeartRate;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class WorkoutFacade {

    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;
    private final BodyWeightService bodyWeightService;
    private final FeedService feedService;
    private final FeedLikeService feedLikeService;
    private final FeedReactionCountService feedReactionCountService;
    private final CommentService commentService;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery) {
        return workoutService.getWorkouts(loginUserId, yearMonth, routineId, updatedSince, pageQuery);
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutService.getWorkoutById(workoutId);
        Feed feed = feedService.getVisibleFeedForWorkout(workout, loginUserId);
        List<Exercise> exercises = exerciseService.getExercisesByIds(workout.exerciseIds());
        List<UUID> personalRecordIds = workoutService.getPersonalRecordIds(workout.getUserId(), workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightService.findWeightAt(workout.getUserId(), workout.getStartedAt());

        return WorkoutDetailResponse.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeight,
                heartRateOf(workout, feed, loginUserId),
                feed == null ? null : feedOf(feed, workout, loginUserId),
                feed != null && feed.isWeightHiddenFrom(loginUserId),
                loginUserId);
    }

    public WorkoutDetailV2Response getWorkoutV2(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutService.getWorkoutById(workoutId);
        Feed feed = feedService.getVisibleFeedForWorkout(workout, loginUserId);
        List<Exercise> exercises = exerciseService.getExercisesByIds(workout.exerciseIds());
        List<UUID> personalRecordIds = workoutService.getPersonalRecordIds(workout.getUserId(), workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightService.findWeightAt(workout.getUserId(), workout.getStartedAt());

        return WorkoutDetailV2Response.of(
                workout,
                exercises,
                personalRecordIds,
                bodyWeight,
                heartRateOf(workout, feed, loginUserId),
                feed == null ? null : feed.getId(),
                feed != null && feed.isWeightHiddenFrom(loginUserId),
                loginUserId);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        Workout created = workoutService.findByUserIdAndClientId(loginUserId, request.clientId());
        if (created != null) {
            created.verifyNotDeleted();
            return CreateWorkoutResponse.from(created);
        }

        profileService.verifyMyProfileExists(loginUserId);
        workoutService.verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseService.getRequiredExercisesByIds(request.exerciseIds());

        return workoutService.createWorkout(loginUserId, request, exercises);
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        workoutService.getOwnedWorkout(loginUserId, workoutId);
        workoutService.verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseService.getRequiredExercisesByIds(request.exerciseIds());

        workoutService.updateWorkout(loginUserId, workoutId, request, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        workoutService.deleteWorkout(loginUserId, workoutId);
    }

    private @Nullable WorkoutHeartRate heartRateOf(Workout workout, @Nullable Feed feed, UUID loginUserId) {
        if (feed != null && feed.isHeartRateHiddenFrom(loginUserId)) {
            return null;
        }
        return workoutService.findHeartRate(workout.getId());
    }

    private WorkoutDetailResponse.FeedResponse feedOf(Feed feed, Workout workout, UUID loginUserId) {
        List<FeedComment> comments = commentService.getVisibleComments(feed.getId(), loginUserId);
        Set<UUID> participantIds = Stream.concat(
                        Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
        List<UserProfile> participants = profileService.getProfilesByUserIds(participantIds);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(workout.exerciseIds());
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(workout.exerciseIds());
        long likeCount = feedReactionCountService.readAll(List.of(feed.getId())).likeCountOf(feed.getId());
        boolean likedByMe = feedLikeService.isLikedBy(feed.getId(), loginUserId);
        CommentLikeCounts commentLikeCounts = commentService.getCommentLikeCounts(feed.getId());
        List<UUID> likedCommentIds = commentService.getLikedCommentIds(feed.getId(), loginUserId);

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
