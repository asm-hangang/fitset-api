package com.fitset.admin.social.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record CommentListResponse(List<CommentResponse> items, boolean hasNext) {

    public record CommentResponse(
            UUID id,
            UUID feedId,
            @Nullable String feedTitle,
            UUID userId,
            @Nullable String nickname,
            String content,
            Instant createdAt) {}

    public static CommentListResponse of(
            Slice<FeedComment> comments,
            List<UserProfile> authors,
            List<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles) {
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, String> titleByFeedId = feeds.stream()
                .collect(toMap(Feed::getId, feed -> requireNonNull(workoutById.get(feed.getWorkoutId()))
                        .title(exerciseMuscles, muscles)));

        return new CommentListResponse(
                comments.getContent().stream()
                        .map(comment -> toComment(
                                comment,
                                titleByFeedId.get(comment.getFeedId()),
                                nicknameOf(authorByUserId, comment.getUserId())))
                        .toList(),
                comments.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> authorByUserId, UUID userId) {
        return Optional.ofNullable(authorByUserId.get(userId))
                .map(profile -> profile.getNickname().getValue())
                .orElse(null);
    }

    private static CommentResponse toComment(
            FeedComment comment, @Nullable String feedTitle, @Nullable String nickname) {
        return new CommentResponse(
                comment.getId(),
                comment.getFeedId(),
                feedTitle,
                comment.getUserId(),
                nickname,
                comment.getContent(),
                comment.getCreatedAt());
    }
}
