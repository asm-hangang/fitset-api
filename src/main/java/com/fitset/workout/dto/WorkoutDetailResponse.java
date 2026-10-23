package com.fitset.workout.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.social.domain.CommentLikeCount;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.FeedMuscleResponse;
import com.fitset.social.dto.UserSummaryResponse;
import com.fitset.user.domain.UserProfile;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.WorkoutHeartRate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record WorkoutDetailResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        Integer calories,
        List<InnerExerciseResponse> exercises,
        InnerHeartRateResponse heartRate,
        InnerFeedResponse feed
) {

    public static WorkoutDetailResponse of(
            Workout workout,
            List<Exercise> exercises,
            List<WorkoutExerciseSet> personalRecords,
            BigDecimal bodyWeight,
            WorkoutHeartRate heartRate,
            InnerFeedResponse feed,
            boolean weightHidden,
            boolean owner
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream()
                .collect(toMap(Exercise::getId, identity()));
        Set<UUID> personalRecordSetIds = personalRecords.stream()
                .map(WorkoutExerciseSet::getId)
                .collect(toUnmodifiableSet());

        return new WorkoutDetailResponse(
                workout.getId(),
                workout.getWorkoutTemplateId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                WorkoutSummaryResponse.pauseOf(
                        workout.getStartedAt(), workout.getEndedAt(), workout.getActiveDuration()),
                workout.getActiveDuration(),
                bodyWeight == null ? null : workout.calories(bodyWeight),
                workout.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(
                                exercise, exerciseById.get(exercise.getExerciseId()), personalRecordSetIds, weightHidden))
                        .toList(),
                heartRate == null ? null : InnerHeartRateResponse.of(heartRate, owner),
                feed);
    }

    public record InnerHeartRateResponse(
            int averageBpm,
            Integer maxBpm,
            List<HeartRateBar> bars,
            List<Integer> zoneSeconds
    ) {

        static InnerHeartRateResponse of(WorkoutHeartRate heartRate, boolean owner) {
            return new InnerHeartRateResponse(heartRate.getAverageBpm(), owner ? heartRate.getMaxBpm() : null,
                    heartRate.getBars(), heartRate.getZoneSeconds());
        }
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<InnerSetResponse> sets
    ) {

        static InnerExerciseResponse of(
                WorkoutExercise workoutExercise,
                Exercise exercise,
                Set<UUID> personalRecordSetIds,
                boolean weightHidden
        ) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutExercise.getSortOrder(),
                    workoutExercise.getSets().stream()
                            .map(set -> InnerSetResponse.of(set, personalRecordSetIds.contains(set.getId()), weightHidden))
                            .toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int sortOrder,
            BigDecimal weight,
            Integer reps,
            Integer duration,
            int rest,
            BigDecimal oneRepMax,
            boolean personalRecord
    ) {

        static InnerSetResponse of(WorkoutExerciseSet set, boolean personalRecord, boolean weightHidden) {
            return new InnerSetResponse(set.getId(), set.getSortOrder(), weightHidden ? null : set.getWeight(),
                    set.getReps(), set.getDuration(), set.getRest(), weightHidden ? null : set.getOneRepMax(),
                    personalRecord);
        }
    }

    public record InnerFeedResponse(
            UUID id,
            UserSummaryResponse author,
            String title,
            String content,
            FeedVisibility visibility,
            boolean hideWeight,
            boolean hideHeartRate,
            List<FeedMuscleResponse> primaryMuscles,
            List<FeedMuscleResponse> secondaryMuscles,
            long likeCount,
            boolean likedByMe,
            List<InnerCommentResponse> comments,
            Instant createdAt
    ) {

        public static InnerFeedResponse of(
                Feed feed,
                Workout workout,
                List<ExerciseMuscle> exerciseMuscles,
                List<Muscle> muscles,
                List<FeedComment> comments,
                List<UserProfile> participants,
                long likeCount,
                boolean likedByMe,
                List<CommentLikeCount> commentLikeCounts,
                List<UUID> likedCommentIds
        ) {
            Map<UUID, UserProfile> profileByUserId = participants.stream()
                    .collect(toMap(UserProfile::getUserId, identity()));
            Map<UUID, Long> likeCountByCommentId = commentLikeCounts.stream()
                    .collect(toMap(CommentLikeCount::commentId, CommentLikeCount::count));
            Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);
            Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

            return new InnerFeedResponse(
                    feed.getId(),
                    UserSummaryResponse.of(profileByUserId.get(feed.getUserId())),
                    workout.title(exerciseMuscles, muscles),
                    feed.getContent(),
                    feed.getVisibility(),
                    feed.isHideWeight(),
                    feed.isHideHeartRate(),
                    FeedMuscleResponse.ofAll(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    FeedMuscleResponse.ofAll(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    likeCount,
                    likedByMe,
                    comments.stream()
                            .map(comment -> new InnerCommentResponse(
                                    comment.getId(),
                                    UserSummaryResponse.of(profileByUserId.get(comment.getUserId())),
                                    comment.getContent(),
                                    likeCountByCommentId.getOrDefault(comment.getId(), 0L),
                                    likedCommentIdSet.contains(comment.getId()),
                                    comment.getCreatedAt()))
                            .toList(),
                    feed.getCreatedAt());
        }
    }

    public record InnerCommentResponse(
            UUID id,
            UserSummaryResponse author,
            String content,
            long likeCount,
            boolean likedByMe,
            Instant createdAt
    ) {
    }
}
