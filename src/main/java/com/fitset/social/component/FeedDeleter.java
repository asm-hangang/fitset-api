package com.fitset.social.component;

import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedDeleter {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final NotificationRepository notificationRepository;

    public void delete(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
    }

    public void delete(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        notificationRepository.deleteAllByCommentId(comment.getId());
        feedCommentRepository.delete(comment);
    }
}
