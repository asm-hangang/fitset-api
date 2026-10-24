package com.fitset.social.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.domain.CommentLikedEvent;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedCommentLike;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.service.FeedService;
import com.fitset.user.service.UserProfileService;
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
    private final FeedService feedService;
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
        feedService.getVisibleFeed(input.loginUserId(), input.feedId());
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(input.commentId(), input.feedId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        if (feedCommentLikeRepository.existsByCommentIdAndUserId(input.commentId(), input.loginUserId())) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, input.loginUserId()));
        eventPublisher.publishEvent(new CommentLikedEvent(comment, input.loginUserId()));
    }
}
