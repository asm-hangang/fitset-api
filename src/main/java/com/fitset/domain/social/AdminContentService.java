package com.fitset.domain.social;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.dto.CommentListResponse;
import com.fitset.admin.dto.FeedListResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.CommentWriter;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedCounts;
import com.fitset.domain.social.feed.FeedLikeRepository;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.feed.FeedWriter;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.Workout;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminContentService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FeedWriter feedWriter;
    private final CommentWriter commentWriter;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(int page, int limit) {
        Slice<Feed> feeds = feedRepository.findLatestPage(getPageRequest(page, limit));
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));

        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIdsOf(feeds));

        List<UUID> feedIds = feedIdsOf(feeds);
        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);

        return FeedListResponse.of(feeds, workouts, exerciseMuscles, muscles, authors, likeCounts, commentCounts);
    }

    @Transactional
    public void deleteFeed(UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        feedWriter.delete(feed);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(int page, int limit) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(getPageRequest(page, limit));
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(commentAuthorIdsOf(comments));

        return CommentListResponse.of(comments, authors);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        FeedComment comment = feedCommentRepository.getById(commentId);
        commentWriter.delete(comment);
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> feedIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getId).toList();
    }

    private List<UUID> workoutIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getWorkoutId).toList();
    }

    private Set<UUID> exerciseIdsOf(List<Workout> workouts) {
        return workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private List<UUID> authorIdsOf(Slice<Feed> feeds) {
        return feeds.getContent().stream().map(Feed::getUserId).toList();
    }

    private List<UUID> commentAuthorIdsOf(Slice<FeedComment> comments) {
        return comments.getContent().stream().map(FeedComment::getUserId).toList();
    }
}
