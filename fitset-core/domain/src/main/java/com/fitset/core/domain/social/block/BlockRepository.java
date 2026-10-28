package com.fitset.core.domain.social.block;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface BlockRepository extends Repository<Block, UUID> {

    @Query("select b from Block b where b.blockerId = :blockerId order by b.createdAt desc, b.id desc")
    Slice<Block> findPageByBlockerId(@Param("blockerId") UUID blockerId, Pageable pageable);

    List<Block> findAllByBlockerIdOrBlockedId(UUID blockerId, UUID blockedId);

    boolean existsByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

    @Query("""
            select count(b) > 0 from Block b
            where (b.blockerId = :userId and b.blockedId = :otherUserId)
               or (b.blockerId = :otherUserId and b.blockedId = :userId)""")
    boolean existsBetween(@Param("userId") UUID userId, @Param("otherUserId") UUID otherUserId);

    Block save(Block block);

    void deleteByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

    @Modifying
    @Query("delete from Block b where b.blockerId = :userId or b.blockedId = :userId")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
