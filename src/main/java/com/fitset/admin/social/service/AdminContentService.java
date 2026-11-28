package com.fitset.admin.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.service.CommentRemover;
import com.fitset.core.social.service.FeedRemover;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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
    private final ExerciseRepository exerciseRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedRemover feedRemover;
    private final CommentRemover commentRemover;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(@Nullable UUID userId, PageQuery pageQuery) {
        Slice<Feed> feeds = feedRepository.findLatestPage(userId, pageQuery.toPageRequest());

        List<UUID> workoutIds =
                feeds.getContent().stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);

        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        List<UUID> authorIds = feeds.getContent().stream().map(Feed::getUserId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIds);

        List<UUID> feedIds = feeds.getContent().stream().map(Feed::getId).toList();
        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);

        return FeedListResponse.of(feeds, workouts, exerciseMuscles, muscles, authors, likeCounts, commentCounts);
    }

    @Transactional
    public void deleteFeed(UUID feedId) {
        Feed feed = feedRepository.getById(feedId);

        feedRemover.remove(feed);
    }

    @Transactional(readOnly = true)
    public FeedDetailResponse getFeed(UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(feed.getWorkoutId());

        Set<UUID> exerciseIds = workout.exerciseIds();
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIds);
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        long likeCount = feedLikeRepository.countByFeedId(feedId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feedId);
        CommentLikeCounts commentLikeCounts = feedCommentLikeRepository.countAllByFeedId(feedId);

        List<UUID> userIds = Stream.concat(
                        Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .distinct()
                .toList();
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return FeedDetailResponse.of(
                feed, workout, exercises, exerciseMuscles, muscles, likeCount, comments, commentLikeCounts, profiles);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(PageQuery pageQuery) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(pageQuery.toPageRequest());
        List<UUID> authorIds =
                comments.getContent().stream().map(FeedComment::getUserId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIds);

        List<UUID> feedIds = comments.getContent().stream()
                .map(FeedComment::getFeedId)
                .distinct()
                .toList();
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return CommentListResponse.of(comments, authors, feeds, workouts, exerciseMuscles, muscles);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        FeedComment comment = feedCommentRepository.getById(commentId);

        commentRemover.remove(comment);
    }
}
