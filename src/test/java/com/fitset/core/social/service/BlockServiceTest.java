package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("차단 서비스")
class BlockServiceTest {
    @org.junit.jupiter.api.BeforeEach
    void existingReferences() {
        org.mockito.Mockito.lenient()
                .when(userProfileRepository.existsByUserId(org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);
    }

    @Mock
    BlockRepository blockRepository;

    @Mock
    FollowRepository followRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    BlockService blockService;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    @DisplayName("회원 간 차단 여부를 검증할 때")
    class VerifyNotBlockedBetween {

        @Test
        @DisplayName("차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void hidesBlockedMember() {
            given(blockRepository.existsBetween(me, target)).willReturn(true);

            assertThatThrownBy(() -> blockService.verifyNotBlockedBetween(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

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
            // given
            given(blockRepository.findPageByBlockerId(eq(me), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            BlockListResponse response = blockService.getBlocks(me, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("차단한 순서대로 프로필과 차단 시각을 붙인다")
        void attachesProfileAndBlockedAtInOrder() {
            // given
            Instant latest = Instant.parse("2026-07-03T09:00:00Z");
            Instant earlier = Instant.parse("2026-07-01T09:00:00Z");
            given(blockRepository.findPageByBlockerId(eq(me), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(blockOf(bob, latest), blockOf(alice, earlier)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(bob, alice)))
                    .willReturn(
                            List.of(UserProfileFixture.profile(alice, "앨리스"), UserProfileFixture.profile(bob, "바비")));

            // when
            BlockListResponse response = blockService.getBlocks(me, PageQuery.of(0, 20));

            // then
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
        @DisplayName("처음 차단하면 저장하고 양방향 팔로우 관계를 지워 지운 쪽만 팔로워 수를 줄이고 언팔로우 이벤트를 발행한다")
        void savesAndDeletesFollowsOnFirstBlock() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(false);
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(1);
            given(followRepository.deleteByFollowerIdAndFolloweeId(target, me)).willReturn(0);

            // when
            blockService.createBlock(me, target);

            // then
            verify(blockRepository).save(any(Block.class));
            verify(userProfileRepository).addFollowerCount(target, -1);
            verify(userProfileRepository, never()).addFollowerCount(eq(me), anyLong());
            verify(eventPublisher).publishEvent(new UnfollowedEvent(me, target));
            verify(eventPublisher, never()).publishEvent(new UnfollowedEvent(target, me));
        }

        @Test
        @DisplayName("이미 차단 중이면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyBlocked() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(true);

            // when
            blockService.createBlock(me, target);

            // then
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        @DisplayName("자기 자신이면 BLOCK_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenSelf() {
            assertThatThrownBy(() -> blockService.createBlock(me, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BLOCK_SELF_NOT_ALLOWED);
            verify(blockRepository, never()).save(any());
            verifyNoInteractions(followRepository);
        }

        @Test
        @DisplayName("상대가 없으면 USER_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void userNotFoundAndNotSaved() {
            given(userProfileRepository.existsByUserId(target)).willReturn(false);

            assertThatThrownBy(() -> blockService.createBlock(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(blockRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("차단을 해제할 때")
    class DeleteBlock {

        @Test
        @DisplayName("요청하면 차단 관계를 지운다")
        void deletesBlock() {
            blockService.deleteBlock(me, target);

            verify(blockRepository).deleteByBlockerIdAndBlockedId(me, target);
        }
    }
}
