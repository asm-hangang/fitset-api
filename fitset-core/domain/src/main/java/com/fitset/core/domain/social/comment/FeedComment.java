package com.fitset.core.domain.social.comment;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.feed.Feed;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "feed_comment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedComment extends BaseEntity {

    private static final int MAX_CONTENT_LENGTH = 500;

    @Column(name = "feed_id", nullable = false)
    private UUID feedId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 500)
    private String content;

    public FeedComment(UUID feedId, UUID userId, String content) {
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        this.feedId = feedId;
        this.userId = userId;
        this.content = content;
    }

    public void verifyRemovableBy(UUID userId, Feed feed) {
        if (!this.userId.equals(userId) && !feed.getUserId().equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_FORBIDDEN);
        }
    }
}
