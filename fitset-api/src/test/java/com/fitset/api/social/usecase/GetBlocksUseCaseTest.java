package com.fitset.api.social.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.social.usecase.output.BlockedUserOutput;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.Block;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GetBlocksUseCaseTest {

    @Mock BlockRepository blockRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks GetBlocksUseCase getBlocksUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    private Block 차단(UUID blockedId, Instant blockedAt) {
        Block block = new Block(me, blockedId);
        ReflectionTestUtils.setField(block, "createdAt", blockedAt);

        return block;
    }

    @Nested
    class 사용자는_차단_목록을_볼_수_있다 {

        @Test
        void 차단한_사용자가_없으면_빈_목록() {
            // given
            given(blockRepository.findPageByBlockerId(eq(me), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetBlocksUseCase.Output output = getBlocksUseCase.execute(new GetBlocksUseCase.Input(me, 0, 20));

            // then
            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 차단한_순서대로_프로필과_차단_시각을_붙인다() {
            // given
            Instant latest = Instant.parse("2026-07-03T09:00:00Z");
            Instant earlier = Instant.parse("2026-07-01T09:00:00Z");
            given(blockRepository.findPageByBlockerId(eq(me), any()))
                    .willReturn(new SliceImpl<>(List.of(차단(bob, latest), 차단(alice, earlier)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(bob, alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스"), UserProfileFixture.profile(bob, "밥")));

            // when
            GetBlocksUseCase.Output output = getBlocksUseCase.execute(new GetBlocksUseCase.Input(me, 0, 20));

            // then
            assertThat(output.items())
                    .extracting(BlockedUserOutput::userId, BlockedUserOutput::nickname,
                            BlockedUserOutput::profileImageUrl, BlockedUserOutput::blockedAt)
                    .containsExactly(
                            tuple(bob, "밥", UserProfileFixture.PROFILE_IMAGE_URL, latest),
                            tuple(alice, "앨리스", UserProfileFixture.PROFILE_IMAGE_URL, earlier));
            assertThat(output.hasNext()).isTrue();
        }
    }
}
