package com.fitset.api.social.usecase;

import com.fitset.api.social.service.FeedVisibilityService;
import com.fitset.api.user.service.ProfileVerificationService;
import com.fitset.core.domain.social.CommentCreatedEvent;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final ProfileVerificationService profileVerificationService;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            String content
    ) {

        FeedComment toComment() {
            return new FeedComment(feedId, loginUserId, content);
        }
    }

    public record Output(
            UUID commentId
    ) {
    }

    public Output execute(Input input) {
        profileVerificationService.verifyProfileExists(input.loginUserId());
        Feed feed = feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());

        FeedComment comment = feedCommentRepository.save(input.toComment());
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));

        return new Output(comment.getId());
    }
}
