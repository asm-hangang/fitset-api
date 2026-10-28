package com.fitset.core.domain.social.block;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "user_block",
        uniqueConstraints = @UniqueConstraint(columnNames = {"blocker_id", "blocked_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Block extends BaseEntity {

    @Column(name = "blocker_id", nullable = false)
    private UUID blockerId;

    @Column(name = "blocked_id", nullable = false)
    private UUID blockedId;

    public Block(UUID blockerId, UUID blockedId) {
        if (blockerId.equals(blockedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
        }
        this.blockerId = blockerId;
        this.blockedId = blockedId;
    }

    public UUID counterpartOf(UUID userId) {
        return blockerId.equals(userId) ? blockedId : blockerId;
    }
}
