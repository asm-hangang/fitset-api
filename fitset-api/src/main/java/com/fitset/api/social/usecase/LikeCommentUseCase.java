package com.fitset.api.social.usecase;

import com.fitset.api.social.service.FeedVisibilityService;
import com.fitset.api.user.service.UserProfileService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.CommentLikedEvent;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.FeedCommentLike;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class LikeCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final UserProfileService userProfileService;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            UUID commentId
    ) {
    }

    public void execute(Input input) {
        userProfileService.verifyProfileExists(input.loginUserId());
        feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(input.commentId(), input.feedId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        if (feedCommentLikeRepository.existsByCommentIdAndUserId(input.commentId(), input.loginUserId())) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, input.loginUserId()));
        eventPublisher.publishEvent(new CommentLikedEvent(comment, input.loginUserId()));
    }
}
