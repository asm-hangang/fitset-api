package com.fitset.api.social.feed.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.feed.GetUserFeedsUseCase.Output;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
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
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            List<FeedCount> likeCounts,
            List<FeedCount> commentCounts,
            List<UUID> likedFeedIds,
            boolean hasNext
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> profileByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByFeedId = likeCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));
        Map<UUID, Long> commentCountByFeedId = commentCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));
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
                            likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                            likedFeedIdSet.contains(feed.getId()),
                            commentCountByFeedId.getOrDefault(feed.getId(), 0L),
                            feed.getCreatedAt());
                })
                .toList(),
                hasNext);
    }
}
