package com.fitset.core.domain.social.block;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.social.BlockPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class BlockRepositoryTest extends RepositoryTestSupport {

    @Autowired
    BlockRepository blockRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Nested
    class 차단_목록은_내가_차단한_사람만_최신순으로_준다 {

        @Test
        void 나를_차단한_사람은_빠진다() {
            BlockPersister.persistBlock(em, me, a);
            BlockPersister.persistBlock(em, me, b);
            BlockPersister.persistBlock(em, a, me);

            assertThat(blockRepository.findPageByBlockerId(me, PageRequest.of(0, 20)).getContent())
                    .extracting(Block::getBlockedId)
                    .containsExactly(b, a);
        }
    }

    @Nested
    class 차단은_어느_쪽이_했든_양방향으로_본다 {

        @Test
        void 내가_했든_당했든_차단_관계다() {
            BlockPersister.persistBlock(em, me, a);
            BlockPersister.persistBlock(em, b, me);

            assertThat(blockRepository.existsBetween(me, a)).isTrue();
            assertThat(blockRepository.existsBetween(me, b)).isTrue();
            assertThat(blockRepository.existsBetween(a, b)).isFalse();
        }

        @Test
        void 내가_하거나_당한_차단만_모은다() {
            BlockPersister.persistBlock(em, me, a);
            BlockPersister.persistBlock(em, b, me);
            BlockPersister.persistBlock(em, a, b);

            assertThat(blockRepository.findAllByBlockerIdOrBlockedId(me, me))
                    .extracting(Block::getBlockerId, Block::getBlockedId)
                    .containsExactlyInAnyOrder(
                            tuple(me, a), tuple(b, me));
        }
    }

    @Nested
    class 탈퇴하면_내가_한_차단과_당한_차단을_지운다 {

        @Test
        void 나와_상관없는_차단은_남긴다() {
            BlockPersister.persistBlock(em, me, a);
            BlockPersister.persistBlock(em, b, me);
            BlockPersister.persistBlock(em, a, b);

            blockRepository.deleteAllInvolvingUser(me);

            assertThat(blockRepository.existsBetween(me, a)).isFalse();
            assertThat(blockRepository.existsBetween(me, b)).isFalse();
            assertThat(blockRepository.existsBetween(a, b)).isTrue();
        }
    }
}
