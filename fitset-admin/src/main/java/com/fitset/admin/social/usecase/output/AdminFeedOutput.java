package com.fitset.admin.social.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedCount;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdminFeedOutput(
        UUID id,
        UUID userId,
        String nickname,
        String title,
        String content,
        FeedVisibility visibility,
        long likeCount,
        long commentCount,
        Instant createdAt
) {

    public static List<AdminFeedOutput> ofAll(
            List<Feed> feeds,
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

        return feeds.stream()
                .map(feed -> new AdminFeedOutput(
                        feed.getId(),
                        feed.getUserId(),
                        authorByUserId.containsKey(feed.getUserId()) ? authorByUserId.get(feed.getUserId()).getNickname() : null,
                        workoutById.get(feed.getWorkoutId()).title(exerciseMuscles, muscles),
                        feed.getContent(),
                        feed.getVisibility(),
                        likeCountByFeedId.getOrDefault(feed.getId(), 0L),
                        commentCountByFeedId.getOrDefault(feed.getId(), 0L),
                        feed.getCreatedAt()))
                .toList();
    }
}
