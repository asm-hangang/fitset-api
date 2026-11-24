package com.fitset.domain.social.feed.timeline;

import com.fitset.global.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "feed_fan_out_outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedFanOutOutbox extends BaseEntity {

    @Column(name = "feed_id", nullable = false, unique = true)
    private UUID feedId;

    public FeedFanOutOutbox(UUID feedId) {
        this.feedId = feedId;
    }
}
