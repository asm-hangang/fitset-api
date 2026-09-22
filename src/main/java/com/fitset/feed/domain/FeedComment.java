package com.fitset.feed.domain;

import com.fitset._common.domain.BaseEntity;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feed_id", nullable = false)
    private Feed feed;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 500)
    private String content;

    FeedComment(Feed feed, UUID userId, String content) {
        this.feed = feed;
        this.userId = userId;
        this.content = content;
    }

    public void verifyRemovableBy(UUID userId) {
        if (!this.userId.equals(userId) && !feed.getUserId().equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_FORBIDDEN);
        }
    }
}
