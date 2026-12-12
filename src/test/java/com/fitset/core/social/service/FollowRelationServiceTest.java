package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.social.repository.FollowerCountRepository;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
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
@DisplayName("팔로우 관계 변경")
class FollowRelationServiceTest {
    @Mock
    FollowRepository followRepository;

    @Mock
    FollowerCountRepository followerCountRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FollowRelationService relations;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    @DisplayName("팔로우할 때")
    class FollowUser {
        @Test
        @DisplayName("처음 팔로우하면 저장하고 팔로우 이벤트를 발행한다")
        void savesAndPublishesEventOnFirstFollow() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(false);
            given(followRepository.save(any(Follow.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            relations.follow(me, target);

            // then
            verify(followRepository).save(any(Follow.class));
            verify(followerCountRepository).addFollowerCount(target, 1);
            verify(eventPublisher).publishEvent(any(FollowedEvent.class));
        }

        @Test
        @DisplayName("이미 팔로우 중이면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyFollowing() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(true);

            // when
            relations.follow(me, target);

            // then
            verify(followRepository, never()).save(any());
            verify(followerCountRepository, never()).addFollowerCount(any(), anyLong());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("자기 자신이면 FOLLOW_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenSelf() {
            assertThatThrownBy(() -> relations.follow(me, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
            verify(followRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("팔로우를 해제할 때")
    class UnfollowUser {
        @Test
        @DisplayName("팔로우 중이면 팔로우 관계를 지우고 지운 만큼 상대 팔로워 수를 줄인다")
        void deletesFollowWhenUserExists() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(1);

            relations.unfollow(me, target);

            verify(followerCountRepository).addFollowerCount(target, -1);
            verify(eventPublisher).publishEvent(new UnfollowedEvent(me, target));
        }

        @Test
        @DisplayName("팔로우 중이 아니면 팔로워 수를 바꾸지 않고 언팔로우 이벤트도 발행하지 않는다")
        void doesNothingWhenNotFollowing() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(0);

            relations.unfollow(me, target);

            verify(followerCountRepository, never()).addFollowerCount(any(), anyLong());
            verifyNoInteractions(eventPublisher);
        }
    }
}
