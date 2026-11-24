package com.fitset.admin.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.dto.CommentListResponse;
import com.fitset.admin.dto.FeedDetailResponse;
import com.fitset.admin.dto.FeedListResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.CommentLikeCounts;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCounts;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(@Nullable UUID userId, PageQuery pageQuery) {
        Slice<Feed> feeds = feedRepository.findLatestPage(userId, pageQuery.toPageRequest());

        List<UUID> workoutIds = feeds.getContent().stream().map(Feed::getWorkoutId).toList();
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

        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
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

        List<UUID> userIds = Stream.concat(Stream.of(feed.getUserId()), comments.stream().map(FeedComment::getUserId))
                .distinct()
                .toList();
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return FeedDetailResponse.of(feed, workout, exercises, exerciseMuscles, muscles, likeCount, comments,
                commentLikeCounts, profiles);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(PageQuery pageQuery) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(pageQuery.toPageRequest());
        List<UUID> authorIds = comments.getContent().stream().map(FeedComment::getUserId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIds);

        List<UUID> feedIds = comments.getContent().stream().map(FeedComment::getFeedId).distinct().toList();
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

        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
