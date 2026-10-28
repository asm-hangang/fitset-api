package com.fitset.api.social.feed.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.feed.GetUserFeedsUseCase.Output;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GetUserFeedsMapper {

    private GetUserFeedsMapper() {
    }

    public static Output toOutput(
            UUID viewerId,
            List<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            FeedCounts likeCounts,
            FeedCounts commentCounts,
            List<UUID> likedFeedIds,
            boolean hasNext
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return new Output(feeds.stream()
                .map(feed -> {
                    Workout workout = requireNonNull(workoutById.get(feed.getWorkoutId()));
                    UserProfile author = requireNonNull(profileByUserId.get(feed.getUserId()));
                    Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);
                    return new Output.Feed(
                            feed.getId(),
                            feed.getWorkoutId(),
                            new Output.Feed.Author(author.getUserId(), author.getNickname(), author.getProfileImageUrl()),
                            workout.title(exerciseMuscles, muscles),
                            feed.getContent(),
                            feed.getSharing().getVisibility(),
                            workout.getStartedAt(),
                            workout.getActiveDuration(),
                            workout.getExercises().size(),
                            workout.setCount(),
                            feed.getSharing().isHideWeight(),
                            feed.getSharing().isHideHeartRate(),
                            feed.isWeightHiddenFrom(viewerId) ? null : workout.getTotalVolume(),
                            feed.isWeightHiddenFrom(viewerId) ? null : workout.maxWeight(),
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
                            likeCounts.countOf(feed.getId()),
                            likedFeedIdSet.contains(feed.getId()),
                            commentCounts.countOf(feed.getId()),
                            feed.getCreatedAt());
                })
                .toList(),
                hasNext);
    }
}
