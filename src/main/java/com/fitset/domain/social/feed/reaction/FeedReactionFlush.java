package com.fitset.domain.social.feed.reaction;

import com.fitset.global.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "feed_reaction_flush")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedReactionFlush extends BaseEntity {

    @Column(name = "batch_id", nullable = false, unique = true)
    private UUID batchId;

    public FeedReactionFlush(UUID batchId) {
        this.batchId = batchId;
    }
}
