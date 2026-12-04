package com.fitset.admin.social.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.admin.social.service.AdminContentService;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminContentFacade {

    private final AdminContentService adminContentService;
    private final FeedService feedService;
    private final CommentService commentService;
    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(@Nullable UUID userId, PageQuery pageQuery) {
        Slice<Feed> feeds = adminContentService.getFeedPage(userId, pageQuery);
        List<Workout> workouts = workoutService.getWorkoutsByIds(workoutIdsOf(feeds.getContent()));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        List<UserProfile> authors = profileService.getProfilesByUserIds(feedAuthorIdsOf(feeds));

        List<UUID> feedIds = feedIdsOf(feeds);
        FeedCounts likeCounts = adminContentService.countLikesByFeedIds(feedIds);
        FeedCounts commentCounts = adminContentService.countCommentsByFeedIds(feedIds);

        return FeedListResponse.of(feeds, workouts, exerciseMuscles, muscles, authors, likeCounts, commentCounts);
    }

    @Transactional
    public void deleteFeed(UUID feedId) {
        feedService.deleteFeedById(feedId);
    }

    @Transactional(readOnly = true)
    public FeedDetailResponse getFeed(UUID feedId) {
        Feed feed = adminContentService.getFeed(feedId);
        Workout workout = workoutService.getWorkoutById(feed.getWorkoutId());

        Set<UUID> exerciseIds = workout.exerciseIds();
        List<Exercise> exercises = exerciseService.getExercisesByIds(exerciseIds);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        long likeCount = adminContentService.countLikes(feedId);
        List<FeedComment> comments = adminContentService.getCommentsByFeedId(feedId);
        CommentLikeCounts commentLikeCounts = adminContentService.countCommentLikes(feedId);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(participantIdsOf(feed, comments));

        return FeedDetailResponse.of(
                feed, workout, exercises, exerciseMuscles, muscles, likeCount, comments, commentLikeCounts, profiles);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(PageQuery pageQuery) {
        Slice<FeedComment> comments = adminContentService.getCommentPage(pageQuery);
        List<UserProfile> authors = profileService.getProfilesByUserIds(commentAuthorIdsOf(comments));

        List<Feed> feeds = adminContentService.getFeedsByIds(commentFeedIdsOf(comments));
        List<Workout> workouts = workoutService.getWorkoutsByIds(workoutIdsOf(feeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return CommentListResponse.of(comments, authors, feeds, workouts, exerciseMuscles, muscles);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        commentService.deleteCommentById(commentId);
    }

    private static List<UUID> workoutIdsOf(List<Feed> feeds) {
        return feeds.stream().map(Feed::getWorkoutId).toList();
    }

    private static Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private static List<UUID> feedAuthorIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getUserId).toList();
    }

    private static List<UUID> feedIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getId).toList();
    }

    private static List<UUID> participantIdsOf(Feed feed, List<FeedComment> comments) {
        return Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .distinct()
                .toList();
    }

    private static List<UUID> commentAuthorIdsOf(Slice<FeedComment> comments) {
        return comments.getContent().stream().map(FeedComment::getUserId).toList();
    }

    private static List<UUID> commentFeedIdsOf(Slice<FeedComment> comments) {
        return comments.getContent().stream()
                .map(FeedComment::getFeedId)
                .distinct()
                .toList();
    }
}
