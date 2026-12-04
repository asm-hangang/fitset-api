package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("차단 서비스")
class BlockServiceTest {

    @Mock
    BlockRepository blockRepository;

    @Mock
    FollowRepository followRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    BlockService blockService;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    @DisplayName("차단할 때")
    class CreateBlock {

        @Test
        @DisplayName("처음 차단하면 저장하고 양방향 팔로우 관계를 지워 지운 쪽의 팔로이 목록과 언팔로우 이벤트를 남긴다")
        void savesAndDeletesFollowsOnFirstBlock() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(false);
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(1);
            given(followRepository.deleteByFollowerIdAndFolloweeId(target, me)).willReturn(0);

            // when
            List<UUID> unfollowedFolloweeIds = blockService.createBlock(me, target);

            // then
            verify(blockRepository).save(any(Block.class));
            assertThat(unfollowedFolloweeIds).containsExactly(target);
            verify(eventPublisher).publishEvent(new UnfollowedEvent(me, target));
            verify(eventPublisher, never()).publishEvent(new UnfollowedEvent(target, me));
        }

        @Test
        @DisplayName("이미 차단 중이면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyBlocked() {
            // given
            given(blockRepository.existsByBlockerIdAndBlockedId(me, target)).willReturn(true);

            // when
            List<UUID> unfollowedFolloweeIds = blockService.createBlock(me, target);

            // then
            assertThat(unfollowedFolloweeIds).isEmpty();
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
