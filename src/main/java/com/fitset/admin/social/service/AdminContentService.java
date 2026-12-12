package com.fitset.admin.social.service;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedComments;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.Feeds;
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
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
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
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public FeedListResponse getFeeds(@Nullable UUID userId, PageQuery pageQuery) {
        Slice<Feed> feeds = feedRepository.findLatestPage(userId, pageQuery.toPageRequest());
        Feeds latestFeeds = new Feeds(feeds.getContent());
        List<Workout> workouts = workoutRepository.findAllByIdIn(latestFeeds.workoutIds());
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(latestFeeds.authorIds());
        List<UUID> feedIds = latestFeeds.ids();
        FeedCounts likeCounts = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(feedIds));
        FeedCounts commentCounts = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(feedIds));

        return FeedListResponse.of(feeds, workouts, authors, likeCounts, commentCounts);
    }

    @Transactional
    public void deleteFeed(UUID feedId) {
        Feed feed = requireFeed(feedId);

        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    @Transactional(readOnly = true)
    public FeedDetailResponse getFeed(UUID feedId) {
        Feed feed = requireFeed(feedId);
        Workout workout = requireActiveWorkout(feed.getWorkoutId());
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(workout.exerciseIds());
        long likeCount = feedLikeRepository.countByFeedId(feedId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feedId);
        CommentLikeCounts commentLikeCounts = new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(feedId));
        List<UserProfile> profiles =
                userProfileRepository.findAllByUserIdIn(new FeedComments(comments).participantIdsOf(feed));

        return FeedDetailResponse.of(feed, workout, exercises, likeCount, comments, commentLikeCounts, profiles);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(PageQuery pageQuery) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(pageQuery.toPageRequest());
        FeedComments latestComments = new FeedComments(comments.getContent());
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(latestComments.authorIds());
        List<Feed> feeds = feedRepository.findAllByIdIn(latestComments.feedIds());

        return CommentListResponse.of(comments, authors, feeds);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        FeedComment comment = requireFeedComment(commentId);

        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(FeedReactionChangedEvent.commentsRemoved(comment.getFeedId(), 1));
    }

    private Workout requireActiveWorkout(UUID id) {
        return workoutRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
    }

    private Feed requireFeed(UUID id) {
        return feedRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private FeedComment requireFeedComment(UUID id) {
        return feedCommentRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }
}
