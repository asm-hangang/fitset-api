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
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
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
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(@Nullable UUID userId, PageQuery pageQuery) {
        Slice<Feed> feeds = feedRepository.findLatestPage(userId, pageQuery.toPageRequest());
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds.getContent()));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(feedAuthorIdsOf(feeds));
        List<UUID> feedIds = feedIdsOf(feeds);
        FeedCounts likeCounts = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(feedIds));
        FeedCounts commentCounts = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(feedIds));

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
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        long likeCount = feedLikeRepository.countByFeedId(feedId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feedId);
        CommentLikeCounts commentLikeCounts = new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(feedId));
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(participantIdsOf(feed, comments));

        return FeedDetailResponse.of(
                feed, workout, exercises, exerciseMuscles, muscles, likeCount, comments, commentLikeCounts, profiles);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(PageQuery pageQuery) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(pageQuery.toPageRequest());
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(commentAuthorIdsOf(comments));
        List<Feed> feeds = feedRepository.findAllByIdIn(commentFeedIdsOf(comments));
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIdsOf(feeds));
        Set<UUID> exerciseIds = exerciseIdsOf(workouts);
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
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
