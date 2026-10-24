package com.fitset.social.usecase;

import com.fitset.social.domain.CommentCreatedEvent;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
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
public class CreateCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedService feedService;
    private final UserProfileService userProfileService;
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
        userProfileService.verifyProfileExists(input.loginUserId());
        Feed feed = feedService.getVisibleFeed(input.loginUserId(), input.feedId());

        FeedComment comment = feedCommentRepository.save(input.toComment());
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));

        return new Output(comment.getId());
    }
}
