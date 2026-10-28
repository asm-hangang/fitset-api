package com.fitset.admin.social.service;

import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedDeletionService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final NotificationRepository notificationRepository;

    public void deleteFeed(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
    }

    public void deleteComment(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        notificationRepository.deleteAllByCommentId(comment.getId());
        feedCommentRepository.delete(comment);
    }
}
