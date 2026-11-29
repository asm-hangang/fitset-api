package com.fitset.admin.metrics.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.metrics.domain.DailyCounts;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.domain.VisibilityCount;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.user.domain.UserProfile;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record SocialMetricsResponse(
        LocalDate startDate,
        LocalDate endDate,
        SummaryResponse current,
        SummaryResponse previous,
        List<DailyResponse> daily,
        List<VisibilityResponse> visibilities,
        List<FeedResponse> topFeeds) {

    public record SummaryResponse(long feedCount, long commentCount, long likeCount, long followCount) {}

    public record DailyResponse(LocalDate date, long feedCount, long commentCount, long likeCount, long followCount) {}

    public record VisibilityResponse(FeedVisibility visibility, long feedCount) {}

    public record FeedResponse(
            UUID id,
            UUID userId,
            @Nullable String nickname,
            String title,
            @Nullable String content,
            long likeCount,
            long commentCount,
            Instant createdAt) {}

    public static SocialMetricsResponse of(
            MetricsPeriod period,
            DailyCounts feeds,
            DailyCounts comments,
            DailyCounts likes,
            DailyCounts follows,
            List<VisibilityCount> visibilities,
            List<FeedCount> mostLikedFeeds,
            List<Feed> topFeeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<UserProfile> authors,
            FeedCounts commentCounts) {
        Map<FeedVisibility, Long> feedCountByVisibility =
                visibilities.stream().collect(toMap(VisibilityCount::visibility, VisibilityCount::feedCount));
        Map<UUID, Feed> feedById = topFeeds.stream().collect(toMap(Feed::getId, identity()));
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new SocialMetricsResponse(
                period.startDate(),
                period.endDate(),
                toSummary(period, feeds, comments, likes, follows),
                toSummary(period.previous(), feeds, comments, likes, follows),
                period.dates().stream()
                        .map(date -> new DailyResponse(
                                date,
                                feeds.countOn(date),
                                comments.countOn(date),
                                likes.countOn(date),
                                follows.countOn(date)))
                        .toList(),
                Arrays.stream(FeedVisibility.values())
                        .map(visibility ->
                                new VisibilityResponse(visibility, feedCountByVisibility.getOrDefault(visibility, 0L)))
                        .toList(),
                mostLikedFeeds.stream()
                        .filter(liked -> feedById.containsKey(liked.feedId()))
                        .map(liked -> {
                            Feed feed = requireNonNull(feedById.get(liked.feedId()));
                            return new FeedResponse(
                                    feed.getId(),
                                    feed.getUserId(),
                                    Optional.ofNullable(authorByUserId.get(feed.getUserId()))
                                            .map(profile ->
                                                    profile.getNickname().getValue())
                                            .orElse(null),
                                    requireNonNull(workoutById.get(feed.getWorkoutId()))
                                            .title(exerciseMuscles, muscles),
                                    feed.getContent(),
                                    liked.count(),
                                    commentCounts.countOf(feed.getId()),
                                    feed.getCreatedAt());
                        })
                        .toList());
    }

    private static SummaryResponse toSummary(
            MetricsPeriod period, DailyCounts feeds, DailyCounts comments, DailyCounts likes, DailyCounts follows) {
        return new SummaryResponse(
                feeds.sumIn(period), comments.sumIn(period), likes.sumIn(period), follows.sumIn(period));
    }
}
