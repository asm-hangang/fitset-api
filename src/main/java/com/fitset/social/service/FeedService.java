package com.fitset.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.admin.dto.AdminCommentResponse;
import com.fitset.admin.dto.AdminFeedResponse;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedCommentLike;
import com.fitset.social.domain.FeedLike;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.social.dto.FeedDetailResponse;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.UserSetting;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserSettingRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final NotificationRepository notificationRepository;
    private final UserSettingRepository userSettingRepository;

    public PaginationResponse<FeedSummaryResponse> getFeeds(UUID loginUserId, int page, int limit) {
        Slice<Feed> found = feedRepository.findTimelinePage(
                loginUserId, FeedVisibility.PRIVATE, PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(
                found.getContent().stream().map(Feed::getUserId).collect(toUnmodifiableSet()));

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        loginUserId,
                        found.getContent(),
                        authors,
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds)),
                found.hasNext());
    }

    public PaginationResponse<FeedSummaryResponse> getUserFeeds(UUID loginUserId, UUID userId, int page, int limit) {
        if (!userProfileRepository.existsByUserId(userId) || blockRepository.existsBetween(loginUserId, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        List<FeedVisibility> visibilities = FeedVisibility.visibleTo(
                userId.equals(loginUserId), followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId));
        Slice<Feed> found = feedRepository.findPageByUserId(
                userId, visibilities, PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();

        return new PaginationResponse<>(
                FeedSummaryResponse.ofAll(
                        loginUserId,
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(List.of(userId)),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds),
                        feedLikeRepository.findFeedIdsLikedBy(loginUserId, feedIds)),
                found.hasNext());
    }

    public FeedDetailResponse getFeed(UUID loginUserId, UUID feedId) {
        Feed found = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        found.verifyVisibleTo(
                loginUserId,
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, found.getUserId()),
                blockRepository.existsBetween(loginUserId, found.getUserId()));
        List<FeedComment> comments = feedCommentRepository.findAllVisibleTo(feedId, loginUserId);
        List<UserProfile> participants = userProfileRepository.findAllByUserIdIn(
                Stream.concat(Stream.of(found.getUserId()), comments.stream().map(FeedComment::getUserId))
                        .collect(toUnmodifiableSet()));

        return FeedDetailResponse.of(
                loginUserId,
                found,
                comments,
                participants,
                feedLikeRepository.countByFeedId(feedId),
                feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId),
                feedCommentLikeRepository.countAllByFeedId(feedId),
                feedCommentLikeRepository.findCommentIdsLikedBy(feedId, loginUserId));
    }

    public PaginationResponse<FollowUserResponse> getLikers(UUID loginUserId, UUID feedId, int page, int limit) {
        Feed found = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        found.verifyVisibleTo(
                loginUserId,
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, found.getUserId()),
                blockRepository.existsBetween(loginUserId, found.getUserId()));
        Slice<UUID> likerIds = feedLikeRepository.findLikerIdPage(
                feedId, loginUserId, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        likerIds.getContent(),
                        userProfileRepository.findAllByUserIdIn(likerIds.getContent()),
                        followRepository.countFollowersByUserIdIn(likerIds.getContent()),
                        followRepository.findFolloweeIdsFollowedBy(loginUserId, likerIds.getContent())),
                likerIds.hasNext());
    }

    public PaginationResponse<AdminFeedResponse> getLatestFeeds(int page, int limit) {
        Slice<Feed> found = feedRepository.findLatestPage(PageQuery.of(page, limit).toPageRequest());
        List<UUID> feedIds = found.getContent().stream().map(Feed::getId).toList();

        return new PaginationResponse<>(
                AdminFeedResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(Feed::getUserId).toList()),
                        feedLikeRepository.countAllByFeedIdIn(feedIds),
                        feedCommentRepository.countAllByFeedIdIn(feedIds)),
                found.hasNext());
    }

    public PaginationResponse<AdminCommentResponse> getLatestComments(int page, int limit) {
        Slice<FeedComment> found = feedCommentRepository.findLatestPage(PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                AdminCommentResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(FeedComment::getUserId).toList())),
                found.hasNext());
    }

    @Transactional
    public UUID createFeed(UUID loginUserId, CreateFeedRequest request) {
        verifyProfileExists(loginUserId);
        Workout workout = workoutRepository.findByIdAndDeletedAtIsNull(request.workoutId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        if (feedRepository.existsByWorkoutId(workout.getId())) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_ALREADY_EXISTS);
        }

        return saveFeed(workout, request);
    }

    @Transactional
    public void createAutoFeed(UUID loginUserId, UUID workoutId) {
        UserSetting userSetting = userSettingRepository.findByUserId(loginUserId)
                .orElseGet(() -> UserSetting.defaultOf(loginUserId));
        if (!userSetting.isWorkoutAutoShareEnabled() || !userProfileRepository.existsByUserId(loginUserId)) {
            return;
        }
        Workout workout = workoutRepository.findByIdAndDeletedAtIsNull(workoutId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));

        saveFeed(workout, new CreateFeedRequest(workoutId, null, null, null));
    }

    @Transactional
    public void deleteFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyOwner(loginUserId);

        deleteWithReactions(feed);
    }

    @Transactional
    public void deleteFeed(UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        deleteWithReactions(feed);
    }

    @Transactional
    public UUID createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(
                loginUserId,
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, feed.getUserId()),
                blockRepository.existsBetween(loginUserId, feed.getUserId()));

        FeedComment comment = feedCommentRepository.save(request.toComment(feedId, loginUserId));
        Notification notification = Notification.comment(feed, comment);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }

        return comment.getId();
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(commentId, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(loginUserId, feed);

        deleteWithReactions(comment);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        FeedComment comment = feedCommentRepository.findById(commentId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));

        deleteWithReactions(comment);
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(
                loginUserId,
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, feed.getUserId()),
                blockRepository.existsBetween(loginUserId, feed.getUserId()));
        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
        Notification notification = Notification.feedLike(feed, loginUserId);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        if (!feedRepository.existsById(feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }

        feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(
                loginUserId,
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, feed.getUserId()),
                blockRepository.existsBetween(loginUserId, feed.getUserId()));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(commentId, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        if (feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, loginUserId)) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, loginUserId));
        Notification notification = Notification.commentLike(comment, loginUserId);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void unlikeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        if (feedCommentRepository.findByIdAndFeedId(commentId, feedId).isEmpty()) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        feedCommentLikeRepository.deleteByCommentIdAndUserId(commentId, loginUserId);
    }

    private UUID saveFeed(Workout workout, CreateFeedRequest request) {
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<Muscle> muscles = muscleRepository.findAllByIdIn(
                exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet()));

        return feedRepository.save(request.toFeed(workout, exerciseMuscles, muscles)).getId();
    }

    private void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private void deleteWithReactions(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
    }

    private void deleteWithReactions(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        notificationRepository.deleteAllByCommentId(comment.getId());
        feedCommentRepository.delete(comment);
    }
}
