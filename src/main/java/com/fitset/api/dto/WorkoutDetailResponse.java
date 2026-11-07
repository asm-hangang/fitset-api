package com.fitset.api.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseType;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.training.workout.domain.HeartRateBar;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutExercise;
import com.fitset.domain.training.workout.domain.WorkoutExerciseSet;
import com.fitset.domain.training.workout.domain.WorkoutHeartRate;
import com.fitset.domain.user.profile.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutDetailResponse(
        UUID id,
        @Nullable UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        @Nullable Integer calories,
        List<ExerciseResponse> exercises,
        @Nullable HeartRateResponse heartRate,
        @Nullable FeedResponse feed
) {

    public record ExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<SetResponse> sets
    ) {
    }

    public record SetResponse(
            UUID id,
            int sortOrder,
            @Nullable BigDecimal weight,
            @Nullable Integer reps,
            @Nullable Integer duration,
            int rest,
            @Nullable BigDecimal oneRepMax,
            boolean personalRecord
    ) {
    }

    public record HeartRateResponse(
            int averageBpm,
            @Nullable Integer maxBpm,
            List<BarResponse> bars,
            List<Integer> zoneSeconds
    ) {
    }

    public record BarResponse(
            int min,
            int max
    ) {
    }

    public record FeedResponse(
            UUID id,
            AuthorResponse author,
            String title,
            @Nullable String content,
            FeedVisibility visibility,
            boolean hideWeight,
            boolean hideHeartRate,
            List<MuscleResponse> primaryMuscles,
            List<MuscleResponse> secondaryMuscles,
            long likeCount,
            boolean likedByMe,
            List<CommentResponse> comments,
            Instant createdAt
    ) {

        public static FeedResponse of(
                Feed feed,
                Workout workout,
                ExerciseMuscles exerciseMuscles,
                List<MuscleCategory> muscles,
                List<FeedComment> comments,
                List<UserProfile> participants,
                long likeCount,
                boolean likedByMe,
                CommentLikeCounts commentLikeCounts,
                List<UUID> likedCommentIds
        ) {
            Map<UUID, UserProfile> profileByUserId = participants.stream()
                    .collect(toMap(UserProfile::getUserId, identity()));
            Set<UUID> likedCommentIdSet = Set.copyOf(likedCommentIds);
            Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);
            UserProfile author = requireNonNull(profileByUserId.get(feed.getUserId()));

            return new FeedResponse(
                    feed.getId(),
                    AuthorResponse.from(author),
                    workout.title(exerciseMuscles, muscles),
                    feed.getContent(),
                    feed.getSharing().getVisibility(),
                    feed.getSharing().isHideWeight(),
                    feed.getSharing().isHideHeartRate(),
                    toMuscles(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    toMuscles(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                    likeCount,
                    likedByMe,
                    comments.stream()
                            .map(comment -> toComment(
                                    comment,
                                    requireNonNull(profileByUserId.get(comment.getUserId())),
                                    commentLikeCounts.countOf(comment.getId()),
                                    likedCommentIdSet.contains(comment.getId())))
                            .toList(),
                    feed.getCreatedAt());
        }

        private static List<MuscleResponse> toMuscles(
                List<MuscleCategory> muscles,
                Map<UUID, Integer> activationByMuscleId
        ) {
            return muscles.stream()
                    .map(muscle -> new MuscleResponse(
                            muscle.getId(),
                            muscle.getName(),
                            requireNonNull(activationByMuscleId.get(muscle.getId()))))
                    .toList();
        }

        private static CommentResponse toComment(
                FeedComment comment,
                UserProfile commenter,
                long likeCount,
                boolean likedByMe
        ) {
            return new CommentResponse(
                    comment.getId(),
                    AuthorResponse.from(commenter),
                    comment.getContent(),
                    likeCount,
                    likedByMe,
                    comment.getCreatedAt());
        }
    }

    public record AuthorResponse(
            UUID userId,
            String nickname,
            String profileImageUrl
    ) {

        public static AuthorResponse from(UserProfile profile) {
            return new AuthorResponse(profile.getUserId(), profile.getNickname().getValue(), profile.getProfileImageUrl().getValue());
        }
    }

    public record MuscleResponse(
            UUID muscleId,
            String name,
            int activation
    ) {
    }

    public record CommentResponse(
            UUID id,
            AuthorResponse author,
            String content,
            long likeCount,
            boolean likedByMe,
            Instant createdAt
    ) {
    }

    public static WorkoutDetailResponse of(
            Workout workout,
            List<Exercise> exercises,
            List<WorkoutExerciseSet> personalRecords,
            @Nullable BigDecimal bodyWeight,
            @Nullable WorkoutHeartRate heartRate,
            @Nullable FeedResponse feed,
            boolean weightHidden,
            UUID viewerId
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
        Set<UUID> personalRecordSetIds = personalRecords.stream()
                .map(WorkoutExerciseSet::getId)
                .collect(toUnmodifiableSet());

        return new WorkoutDetailResponse(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.pause(),
                workout.getActiveDuration(),
                bodyWeight == null ? null : workout.calories(bodyWeight),
                workout.getExercises().stream()
                        .map(workoutExercise -> toExercise(
                                workoutExercise,
                                requireNonNull(exerciseById.get(workoutExercise.getExerciseId())),
                                personalRecordSetIds,
                                weightHidden))
                        .toList(),
                heartRate == null ? null : toHeartRate(heartRate, viewerId),
                feed);
    }

    private static ExerciseResponse toExercise(
            WorkoutExercise workoutExercise,
            Exercise exercise,
            Set<UUID> personalRecordSetIds,
            boolean weightHidden
    ) {
        return new ExerciseResponse(
                workoutExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                workoutExercise.getSortOrder(),
                workoutExercise.getSets().stream()
                        .map(set -> toSet(set, personalRecordSetIds.contains(set.getId()), weightHidden))
                        .toList());
    }

    private static SetResponse toSet(WorkoutExerciseSet set, boolean personalRecord, boolean weightHidden) {
        return new SetResponse(
                set.getId(),
                set.getSortOrder(),
                weightHidden ? null : set.getWeight(),
                set.getReps(),
                set.getDuration(),
                set.getRest(),
                weightHidden ? null : set.oneRepMax(),
                personalRecord);
    }

    private static HeartRateResponse toHeartRate(WorkoutHeartRate heartRate, UUID viewerId) {
        return new HeartRateResponse(
                heartRate.getAverageBpm(),
                heartRate.isMaxBpmHiddenFrom(viewerId) ? null : heartRate.getMaxBpm(),
                toBars(heartRate.getBars()),
                heartRate.getZoneSeconds());
    }

    private static List<BarResponse> toBars(List<HeartRateBar> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new BarResponse(bar.min(), bar.max()))
                .toList();
    }
}
