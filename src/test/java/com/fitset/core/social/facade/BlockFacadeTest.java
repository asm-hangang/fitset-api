package com.fitset.core.social.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.core.social.service.BlockService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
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
@DisplayName("차단 파사드")
class BlockFacadeTest {

    @Mock
    BlockService blockService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    BlockFacade blockFacade;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    @DisplayName("차단 목록을 조회할 때")
    class GetBlocks {

        private final UUID alice = UUID.randomUUID();
        private final UUID bob = UUID.randomUUID();

        private Block blockOf(UUID blockedId, Instant blockedAt) {
            Block block = new Block(me, blockedId);
            ReflectionTestUtils.setField(block, "createdAt", blockedAt);

            return block;
        }

        @Test
        @DisplayName("차단한 사용자가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoBlock() {
            given(blockService.getBlocks(me, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));
            given(profileService.getProfilesByUserIds(List.of())).willReturn(List.of());

            BlockListResponse response = blockFacade.getBlocks(me, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("차단한 순서대로 프로필과 차단 시각을 붙인다")
        void attachesProfileAndBlockedAtInOrder() {
            Instant latest = Instant.parse("2026-07-03T09:00:00Z");
            Instant earlier = Instant.parse("2026-07-01T09:00:00Z");
            given(blockService.getBlocks(me, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(
                            List.of(blockOf(bob, latest), blockOf(alice, earlier)), PageRequest.of(0, 20), true));
            given(profileService.getProfilesByUserIds(List.of(bob, alice)))
                    .willReturn(
                            List.of(UserProfileFixture.profile(alice, "앨리스"), UserProfileFixture.profile(bob, "바비")));

            BlockListResponse response = blockFacade.getBlocks(me, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(
                            BlockListResponse.UserResponse::userId,
                            BlockListResponse.UserResponse::nickname,
                            BlockListResponse.UserResponse::profileImageUrl,
                            BlockListResponse.UserResponse::blockedAt)
                    .containsExactly(
                            tuple(bob, "바비", UserProfileFixture.PROFILE_IMAGE_URL, latest),
                            tuple(alice, "앨리스", UserProfileFixture.PROFILE_IMAGE_URL, earlier));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("차단할 때")
    class CreateBlock {

        @Test
        @DisplayName("차단으로 끊긴 팔로우의 대상만 팔로워 수를 줄인다")
        void decrementsFollowerCountOnlyForUnfollowed() {
            given(blockService.createBlock(me, target)).willReturn(List.of(target));

            blockFacade.createBlock(me, target);

            verify(profileService).verifyExistsByUserId(target);
            verify(profileService).addFollowerCount(target, -1);
            verify(profileService, never()).addFollowerCount(me, -1);
        }

        @Test
        @DisplayName("상대가 없으면 USER_NOT_FOUND 예외가 발생하고 차단하지 않는다")
        void userNotFoundAndNotBlocked() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(profileService)
                    .verifyExistsByUserId(target);

            assertThatThrownBy(() -> blockFacade.createBlock(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(blockService);
            verify(profileService, never()).addFollowerCount(any(), anyLong());
        }
    }

    @Nested
    @DisplayName("차단을 해제할 때")
    class DeleteBlock {

        @Test
        @DisplayName("차단 서비스에 위임한다")
        void delegatesToService() {
            blockFacade.deleteBlock(me, target);

            verify(blockService).deleteBlock(me, target);
        }
    }
}
