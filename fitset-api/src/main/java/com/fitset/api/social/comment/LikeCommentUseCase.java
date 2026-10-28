package com.fitset.api.social.comment;

import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.social.CommentLikedEvent;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.FeedCommentLike;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            UUID commentId
    ) {
    }

    public void execute(Input input) {
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());
        FeedComment comment = feedCommentRepository.getByIdAndFeedId(input.commentId(), input.feedId());
        if (feedCommentLikeRepository.existsByCommentIdAndUserId(input.commentId(), input.loginUserId())) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, input.loginUserId()));
        eventPublisher.publishEvent(new CommentLikedEvent(comment, input.loginUserId()));
    }
}
