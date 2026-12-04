package com.fitset.admin.social.service;

import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.global.common.PageQuery;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminContentService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;

    @Transactional(readOnly = true)
    public Slice<Feed> getFeedPage(@Nullable UUID userId, PageQuery pageQuery) {
        return feedRepository.findLatestPage(userId, pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public Feed getFeed(UUID feedId) {
        return feedRepository.getById(feedId);
    }

    @Transactional(readOnly = true)
    public List<Feed> getFeedsByIds(Collection<UUID> feedIds) {
        return feedRepository.findAllByIdIn(feedIds);
    }

    @Transactional(readOnly = true)
    public FeedCounts countLikesByFeedIds(Collection<UUID> feedIds) {
        return feedLikeRepository.countAllByFeedIdIn(feedIds);
    }

    @Transactional(readOnly = true)
    public FeedCounts countCommentsByFeedIds(Collection<UUID> feedIds) {
        return feedCommentRepository.countAllByFeedIdIn(feedIds);
    }

    @Transactional(readOnly = true)
    public long countLikes(UUID feedId) {
        return feedLikeRepository.countByFeedId(feedId);
    }

    @Transactional(readOnly = true)
    public List<FeedComment> getCommentsByFeedId(UUID feedId) {
        return feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feedId);
    }

    @Transactional(readOnly = true)
    public CommentLikeCounts countCommentLikes(UUID feedId) {
        return feedCommentLikeRepository.countAllByFeedId(feedId);
    }

    @Transactional(readOnly = true)
    public Slice<FeedComment> getCommentPage(PageQuery pageQuery) {
        return feedCommentRepository.findLatestPage(pageQuery.toPageRequest());
    }
}
