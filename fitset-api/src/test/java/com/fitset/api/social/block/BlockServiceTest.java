package com.fitset.api.social.block;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.api.social.block.dto.BlockListResponse;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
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
class BlockServiceTest {

    @Mock BlockRepository blockRepository;
    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks BlockService blockService;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    class 사용자는_차단_목록을_볼_수_있다 {

        private final UUID alice = UUID.randomUUID();
        private final UUID bob = UUID.randomUUID();

        private Block 차단(UUID blockedId, Instant blockedAt) {
            Block block = new Block(me, blockedId);
            ReflectionTestUtils.setField(block, "createdAt", blockedAt);

            return block;
        }

        @Test
        void 차단한_사용자가_없으면_빈_목록() {
            // given
            given(blockRepository.findPageByBlockerId(eq(me), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            BlockListResponse response = blockService.getBlocks(me, 0, 20);

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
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
            BlockListResponse response = blockService.getBlocks(me, 0, 20);

            // then
            assertThat(response.items())
                    .extracting(BlockListResponse.UserResponse::userId, BlockListResponse.UserResponse::nickname,
                            BlockListResponse.UserResponse::profileImageUrl, BlockListResponse.UserResponse::blockedAt)
                    .containsExactly(
                            tuple(bob, "밥", UserProfileFixture.PROFILE_IMAGE_URL, latest),
                            tuple(alice, "앨리스", UserProfileFixture.PROFILE_IMAGE_URL, earlier));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    class 사용자는_다른_사용자를_차단할_수_있다 {

        @Test
        void 처음_차단하면_저장하고_양방향_팔로우_관계를_지운다() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(false);

            // when
            blockService.createBlock(me, target);

            // then
            verify(blockRepository).save(any(Block.class));
            verify(followRepository).deleteByFollowerIdAndFolloweeId(me, target);
            verify(followRepository).deleteByFollowerIdAndFolloweeId(target, me);
        }

        @Test
        void 이미_차단_중이면_다시_저장하지_않는다() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(true);

            // when
            blockService.createBlock(me, target);

            // then
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        void 자기_자신이면_BLOCK_SELF_NOT_ALLOWED_예외() {
            assertThatThrownBy(() -> blockService.createBlock(me, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        void 상대가_없으면_USER_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userProfileRepository).verifyExistsByUserId(target);

            assertThatThrownBy(() -> blockService.createBlock(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(blockRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_차단을_해제할_수_있다 {

        @Test
        void 요청하면_차단_관계를_지운다() {
            blockService.deleteBlock(me, target);

            verify(blockRepository).deleteByBlockerIdAndBlockedId(me, target);
        }
    }
}
