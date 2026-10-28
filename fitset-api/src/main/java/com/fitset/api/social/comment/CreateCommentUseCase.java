package com.fitset.api.social.comment;

import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CreateCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            String content
    ) {
    }

    public record Output(
            UUID commentId
    ) {
    }

    @Transactional
    public Output execute(Input input) {
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        Feed feed = feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());

        FeedComment comment = feedCommentRepository.save(
                new FeedComment(input.feedId(), input.loginUserId(), input.content()));
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));

        return new Output(comment.getId());
    }
}
