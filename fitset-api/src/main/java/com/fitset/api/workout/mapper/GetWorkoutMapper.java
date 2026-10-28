package com.fitset.api.workout.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.GetWorkoutUseCase.Output;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.social.comment.CommentLikeCount;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class GetWorkoutMapper {

    private GetWorkoutMapper() {
    }

    public static Output toOutput(
            Workout workout,
            List<Exercise> exercises,
            List<WorkoutExerciseSet> personalRecords,
            @Nullable BigDecimal bodyWeight,
            @Nullable WorkoutHeartRate heartRate,
            Output.@Nullable Feed feed,
            boolean weightHidden,
            UUID viewerId
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
        Set<UUID> personalRecordSetIds = personalRecords.stream()
                .map(WorkoutExerciseSet::getId)
                .collect(toUnmodifiableSet());

        return new Output(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.pause(),
                workout.getActiveDuration(),
                bodyWeight == null ? null : workout.calories(bodyWeight),
                workout.getExercises().stream()
                        .map(workoutExercise -> {
                            Exercise exercise = requireNonNull(exerciseById.get(workoutExercise.getExerciseId()));
                            return new Output.Exercise(
                                    workoutExercise.getId(),
                                    exercise.getId(),
                                    exercise.getName(),
                                    exercise.getExerciseType(),
                                    workoutExercise.getSortOrder(),
                                    workoutExercise.getSets().stream()
                                            .map(set -> new Output.Exercise.Set(
                                                    set.getId(),
                                                    set.getSortOrder(),
                                                    weightHidden ? null : set.getWeight(),
                                                    set.getReps(),
                                                    set.getDuration(),
                                                    set.getRest(),
                                                    weightHidden ? null : set.oneRepMax(),
                                                    personalRecordSetIds.contains(set.getId())))
                                            .toList());
                        })
                        .toList(),
                heartRate == null ? null : new Output.HeartRate(
                        heartRate.getAverageBpm(),
                        heartRate.isMaxBpmHiddenFrom(viewerId) ? null : heartRate.getMaxBpm(),
                        toBars(heartRate.getBars()),
                        heartRate.getZoneSeconds()),
                feed);
    }

    public static Output.Feed toFeed(
            Feed feed,
            Workout workout,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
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
        UserProfile author = requireNonNull(profileByUserId.get(feed.getUserId()));

        return new Output.Feed(
                feed.getId(),
                new Output.Feed.Author(author.getUserId(), author.getNickname(), author.getProfileImageUrl()),
                workout.title(exerciseMuscles, muscles),
                feed.getContent(),
                feed.getSharing().getVisibility(),
                feed.getSharing().isHideWeight(),
                feed.getSharing().isHideHeartRate(),
                workout.primaryMuscles(exerciseMuscles, muscles).stream()
                        .map(muscle -> new Output.Feed.Muscle(
                                muscle.getId(),
                                muscle.getName(),
                                requireNonNull(activationByMuscleId.get(muscle.getId()))))
                        .toList(),
                workout.secondaryMuscles(exerciseMuscles, muscles).stream()
                        .map(muscle -> new Output.Feed.Muscle(
                                muscle.getId(),
                                muscle.getName(),
                                requireNonNull(activationByMuscleId.get(muscle.getId()))))
                        .toList(),
                likeCount,
                likedByMe,
                comments.stream()
                        .map(comment -> {
                            UserProfile commenter = requireNonNull(profileByUserId.get(comment.getUserId()));
                            return new Output.Feed.Comment(
                                    comment.getId(),
                                    new Output.Feed.Author(
                                            commenter.getUserId(), commenter.getNickname(), commenter.getProfileImageUrl()),
                                    comment.getContent(),
                                    likeCountByCommentId.getOrDefault(comment.getId(), 0L),
                                    likedCommentIdSet.contains(comment.getId()),
                                    comment.getCreatedAt());
                        })
                        .toList(),
                feed.getCreatedAt());
    }

    private static List<Output.HeartRate.Bar> toBars(List<HeartRateBar> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new Output.HeartRate.Bar(bar.min(), bar.max()))
                .toList();
    }
}
