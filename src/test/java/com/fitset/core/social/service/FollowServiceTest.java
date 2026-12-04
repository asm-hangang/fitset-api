package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("팔로우 서비스")
class FollowServiceTest {

    @Mock
    FollowRepository followRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FollowService followService;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    @DisplayName("팔로우할 때")
    class CreateFollow {

        @Test
        @DisplayName("처음 팔로우하면 저장하고 팔로우 이벤트를 발행하고 true 를 돌려준다")
        void savesAndPublishesEventOnFirstFollow() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(false);
            given(followRepository.save(any(Follow.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            boolean created = followService.createFollow(me, target);

            // then
            assertThat(created).isTrue();
            verify(followRepository).save(any(Follow.class));
            verify(eventPublisher).publishEvent(any(FollowedEvent.class));
        }

        @Test
        @DisplayName("이미 팔로우 중이면 다시 저장하지 않고 false 를 돌려준다")
        void doesNotSaveWhenAlreadyFollowing() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(true);

            // when
            boolean created = followService.createFollow(me, target);

            // then
            assertThat(created).isFalse();
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("자기 자신이면 FOLLOW_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenSelf() {
            assertThatThrownBy(() -> followService.createFollow(me, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
            verify(followRepository, never()).save(any());
        }

        @Test
        @DisplayName("차단 관계면 팔로우하지 않는다")
        void doesNotFollowWhenBlocked() {
            // given
            given(blockRepository.existsBetween(me, target)).willReturn(true);

            // when & then
            assertThatThrownBy(() -> followService.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("팔로우를 취소할 때")
    class DeleteFollow {

        @Test
        @DisplayName("팔로우 중이면 지우고 언팔로우 이벤트를 발행하고 true 를 돌려준다")
        void deletesFollowAndPublishesEvent() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(1);

            boolean deleted = followService.deleteFollow(me, target);

            assertThat(deleted).isTrue();
            verify(eventPublisher).publishEvent(new UnfollowedEvent(me, target));
        }

        @Test
        @DisplayName("팔로우 중이 아니면 이벤트를 발행하지 않고 false 를 돌려준다")
        void doesNothingWhenNotFollowing() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(0);

            boolean deleted = followService.deleteFollow(me, target);

            assertThat(deleted).isFalse();
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("팔로워 페이지를 조회할 때")
    class GetFollowerPage {

        @Test
        @DisplayName("차단 관계인 사용자는 빼고 조회한다")
        void excludesBlockedUsers() {
            // given
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(me, bob)));
            given(followRepository.findFollowerPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(alice, target)), PageRequest.of(0, 20), false));

            // when
            Slice<Follow> result = followService.getFollowerPage(me, target, PageQuery.of(0, 20));

            // then
            assertThat(result.getContent()).extracting(Follow::getFollowerId).containsExactly(alice);
        }

        @Test
        @DisplayName("상대와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenBlocked() {
            given(blockRepository.existsBetween(me, target)).willReturn(true);

            assertThatThrownBy(() -> followService.getFollowerPage(me, target, PageQuery.of(0, 20)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("팔로잉 페이지를 조회할 때")
    class GetFollowingPage {

        @Test
        @DisplayName("차단 관계인 사용자는 빼고 조회한다")
        void excludesBlockedUsers() {
            // given
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(me, bob)));
            given(followRepository.findFollowingPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(target, alice)), PageRequest.of(0, 20), false));

            // when
            Slice<Follow> result = followService.getFollowingPage(me, target, PageQuery.of(0, 20));

            // then
            assertThat(result.getContent()).extracting(Follow::getFolloweeId).containsExactly(alice);
        }

        @Test
        @DisplayName("상대와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenBlocked() {
            given(blockRepository.existsBetween(me, target)).willReturn(true);

            assertThatThrownBy(() -> followService.getFollowingPage(me, target, PageQuery.of(0, 20)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
