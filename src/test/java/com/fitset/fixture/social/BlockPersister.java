package com.fitset.fixture.social;

import com.fitset.social.domain.Block;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class BlockPersister {

    private BlockPersister() {}

    public static void persistBlock(EntityManager em, UUID blockerId, UUID blockedId) {
        em.persist(new Block(blockerId, blockedId));

        em.flush();
        em.clear();
    }
}
