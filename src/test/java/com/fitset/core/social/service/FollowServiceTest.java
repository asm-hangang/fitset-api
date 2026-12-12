package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("팔로우 서비스")
class FollowServiceTest {
    @org.junit.jupiter.api.BeforeEach
    void existingReferences() {
        org.mockito.Mockito.lenient()
                .when(userProfileRepository.existsByUserId(org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);
    }

    @Mock
    FollowRepository followRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    BlockService blockService;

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
        @DisplayName("처음 팔로우하면 저장하고 팔로우 이벤트를 발행한다")
        void savesAndPublishesEventOnFirstFollow() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(false);
            given(followRepository.save(any(Follow.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            followService.createFollow(me, target);

            // then
            verify(followRepository).save(any(Follow.class));
            verify(userProfileRepository).addFollowerCount(target, 1);
            verify(eventPublisher).publishEvent(any(FollowedEvent.class));
        }

        @Test
        @DisplayName("이미 팔로우 중이면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyFollowing() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(true);

            // when
            followService.createFollow(me, target);

            // then
            verify(followRepository, never()).save(any());
            verify(userProfileRepository, never()).addFollowerCount(any(), anyLong());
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
            doThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .when(blockService)
                    .verifyNotBlockedBetween(me, target);

            // when & then
            assertThatThrownBy(() -> followService.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            given(userProfileRepository.existsByUserId(me)).willReturn(false);

            assertThatThrownBy(() -> followService.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(followRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("팔로우를 취소할 때")
    class DeleteFollow {

        @Test
        @DisplayName("상대가 존재하면 팔로우 관계를 지우고 지운 만큼 상대 팔로워 수를 줄인다")
        void deletesFollowWhenUserExists() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(1);

            followService.deleteFollow(me, target);

            verify(userProfileRepository).existsByUserId(target);
            verify(userProfileRepository).addFollowerCount(target, -1);
            verify(eventPublisher).publishEvent(new UnfollowedEvent(me, target));
        }

        @Test
        @DisplayName("팔로우 중이 아니면 팔로워 수를 바꾸지 않고 언팔로우 이벤트도 발행하지 않는다")
        void doesNothingWhenNotFollowing() {
            given(followRepository.deleteByFollowerIdAndFolloweeId(me, target)).willReturn(0);

            followService.deleteFollow(me, target);

            verify(userProfileRepository, never()).addFollowerCount(any(), anyLong());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("상대가 없으면 USER_NOT_FOUND 예외가 발생하고 지우지 않는다")
        void userNotFoundAndNotDeleted() {
            given(userProfileRepository.existsByUserId(target)).willReturn(false);

            assertThatThrownBy(() -> followService.deleteFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).deleteByFollowerIdAndFolloweeId(me, target);
        }
    }

    @Nested
    @DisplayName("팔로워 목록을 조회할 때")
    class GetFollowers {

        @Test
        @DisplayName("팔로워가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFollower() {
            // given
            given(followRepository.findFollowerPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("팔로워마다 프로필과 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesProfileFollowerCountAndFollowing() {
            // given
            given(followRepository.findFollowerPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(alice, target), new Follow(bob, target)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(
                            UserProfileFixture.profile(bob, "바비"),
                            UserProfileFixture.profileWithFollowers(alice, "앨리스", 3L)));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(bob));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(
                            FollowUserListResponse.UserResponse::userId,
                            FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount,
                            FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(alice, "앨리스", 3L, false), tuple(bob, "바비", 0L, true));
            assertThat(response.items())
                    .extracting(FollowUserListResponse.UserResponse::profileImageUrl)
                    .containsOnly(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("차단 관계인 사용자는 팔로워 목록에서 뺀다")
        void excludesBlockedUsers() {
            // given
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(me, bob)));
            given(followRepository.findFollowerPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(alice, target)), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스")));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(FollowUserListResponse.UserResponse::userId)
                    .containsExactly(alice);
        }

        @Test
        @DisplayName("사용자가 없거나 나와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenMissingOrBlocked() {
            doThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .when(blockService)
                    .verifyNotBlockedBetween(me, target);

            assertThatThrownBy(() -> followService.getFollowers(me, target, PageQuery.of(0, 20)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("팔로잉 목록을 조회할 때")
    class GetFollowings {

        @Test
        @DisplayName("팔로잉이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFollowing() {
            // given
            given(followRepository.findFollowingPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("팔로잉마다 프로필과 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesProfileFollowerCountAndFollowing() {
            // given
            given(followRepository.findFollowingPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(target, alice), new Follow(target, bob)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(
                            UserProfileFixture.profile(alice, "앨리스"),
                            UserProfileFixture.profileWithFollowers(bob, "바비", 5L)));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(
                            FollowUserListResponse.UserResponse::userId,
                            FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount,
                            FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(alice, "앨리스", 0L, true), tuple(bob, "바비", 5L, false));
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("차단 관계인 사용자는 팔로잉 목록에서 뺀다")
        void excludesBlockedUsers() {
            // given
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(me, bob)));
            given(followRepository.findFollowingPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(target, alice)), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스")));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, PageQuery.of(0, 20));

            // then
            assertThat(response.items())
                    .extracting(FollowUserListResponse.UserResponse::userId)
                    .containsExactly(alice);
        }

        @Test
        @DisplayName("사용자가 없거나 나와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenMissingOrBlocked() {
            doThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .when(blockService)
                    .verifyNotBlockedBetween(me, target);

            assertThatThrownBy(() -> followService.getFollowings(me, target, PageQuery.of(0, 20)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("팔로우를 지우기 전에 팔로워 수를 줄이고 차단도 지운다")
        void subtractsFollowerCountBeforeDeletingFollows() {
            UUID userId = UUID.randomUUID();

            followService.deleteAllOf(userId);

            InOrder order = inOrder(userProfileRepository, followRepository);
            order.verify(userProfileRepository).subtractFollowerCountOfFolloweesOf(userId);
            order.verify(followRepository).deleteAllInvolvingUser(userId);
            verify(blockRepository).deleteAllInvolvingUser(userId);
        }
    }
}
