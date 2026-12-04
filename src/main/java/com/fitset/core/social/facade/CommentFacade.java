package com.fitset.core.social.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentRequest;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CommentFacade {

    private final CommentService commentService;
    private final ProfileService profileService;

    @Transactional(readOnly = true)
    public CommentListResponse getComments(UUID loginUserId, UUID feedId) {
        List<FeedComment> comments = commentService.getFeedComments(loginUserId, feedId);
        List<UserProfile> commenters = profileService.getProfilesByUserIds(commenterIdsOf(comments));
        CommentLikeCounts likeCounts = commentService.getCommentLikeCounts(feedId);
        List<UUID> likedCommentIds = commentService.getLikedCommentIds(feedId, loginUserId);

        return CommentListResponse.of(comments, commenters, likeCounts, likedCommentIds);
    }

    @Transactional
    public CreateCommentResponse createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        profileService.verifyMyProfileExists(loginUserId);

        return commentService.createComment(loginUserId, feedId, request);
    }

    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        commentService.deleteComment(loginUserId, feedId, commentId);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        profileService.verifyMyProfileExists(loginUserId);
        commentService.likeComment(loginUserId, feedId, commentId);
    }

    public void unlikeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        commentService.unlikeComment(loginUserId, feedId, commentId);
    }

    private static Set<UUID> commenterIdsOf(List<FeedComment> comments) {
        return comments.stream().map(FeedComment::getUserId).collect(toUnmodifiableSet());
    }
}
