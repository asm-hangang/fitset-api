package com.fitset.domain.social.feed.service;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedWriter {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void delete(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }
}
