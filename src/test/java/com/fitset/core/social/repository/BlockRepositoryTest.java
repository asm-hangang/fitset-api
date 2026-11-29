package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.social.domain.Block;
import com.fitset.core.support.RepositoryTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("차단 리포지토리")
class BlockRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Nested
    @DisplayName("차단 목록을 조회할 때")
    class FindPageByBlockerId {

        @Test
        @DisplayName("나를 차단한 사람은 빠진다")
        void excludesWhoBlockedMe() {
            blockRepository.save(new Block(me, a));
            blockRepository.save(new Block(me, b));
            blockRepository.save(new Block(a, me));

            assertThat(blockRepository
                            .findPageByBlockerId(me, PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Block::getBlockedId)
                    .containsExactly(b, a);
        }
    }

    @Nested
    @DisplayName("양방향 차단 관계를 볼 때")
    class BidirectionalBlocks {

        @Test
        @DisplayName("내가 했든 당했든 차단 관계다")
        void existsWhetherBlockerOrBlocked() {
            blockRepository.save(new Block(me, a));
            blockRepository.save(new Block(b, me));

            assertThat(blockRepository.existsBetween(me, a)).isTrue();
            assertThat(blockRepository.existsBetween(me, b)).isTrue();
            assertThat(blockRepository.existsBetween(a, b)).isFalse();
        }

        @Test
        @DisplayName("내가 하거나 당한 차단만 모은다")
        void collectsOnlyBlocksInvolvingMe() {
            blockRepository.save(new Block(me, a));
            blockRepository.save(new Block(b, me));
            blockRepository.save(new Block(a, b));

            assertThat(blockRepository.findAllByBlockerIdOrBlockedId(me, me))
                    .extracting(Block::getBlockerId, Block::getBlockedId)
                    .containsExactlyInAnyOrder(tuple(me, a), tuple(b, me));
        }

        @Test
        @DisplayName("내가 차단한 사람과 나를 차단한 사람이 모두 닿을 수 없는 사용자다")
        void findsCounterpartsOfBlocksInvolvingMe() {
            blockRepository.save(new Block(me, a));
            blockRepository.save(new Block(b, me));
            blockRepository.save(new Block(a, b));

            assertThat(blockRepository.findUnreachableUserIds(me)).containsExactlyInAnyOrder(a, b);
        }
    }

    @Nested
    @DisplayName("사용자가 얽힌 차단을 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("나와 상관없는 차단은 남긴다")
        void keepsUnrelatedBlocks() {
            blockRepository.save(new Block(me, a));
            blockRepository.save(new Block(b, me));
            blockRepository.save(new Block(a, b));

            blockRepository.deleteAllInvolvingUser(me);

            assertThat(blockRepository.existsBetween(me, a)).isFalse();
            assertThat(blockRepository.existsBetween(me, b)).isFalse();
            assertThat(blockRepository.existsBetween(a, b)).isTrue();
        }
    }
}
