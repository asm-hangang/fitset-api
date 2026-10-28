package com.fitset.admin.social.usecase.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.social.usecase.AdminGetLatestFeedsUseCase.Output;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class AdminGetLatestFeedsMapper {

    private AdminGetLatestFeedsMapper() {
    }

    public static Output toOutput(
            Slice<Feed> feeds,
            List<Workout> workouts,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            List<FeedCount> likeCounts,
            List<FeedCount> commentCounts
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> likeCountByFeedId = likeCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));
        Map<UUID, Long> commentCountByFeedId = commentCounts.stream().collect(toMap(FeedCount::feedId, FeedCount::count));

        return new Output(
                feeds.getContent().stream()
                        .map(feed -> new Output.Feed(
                                feed.getId(),
                                feed.getUserId(),
                                Optional.ofNullable(authorByUserId.get(feed.getUserId()))
                                        .map(UserProfile::getNickname)
                                        .orElse(null),
                                requireNonNull(workoutById.get(feed.getWorkoutId())).title(exerciseMuscles, muscles),
                                feed.getContent(),
                                feed.getSharing().getVisibility(),
                                likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                                commentCountByFeedId.getOrDefault(feed.getId(), 0L),
                                feed.getCreatedAt()))
                        .toList(),
                feeds.hasNext());
    }
}
