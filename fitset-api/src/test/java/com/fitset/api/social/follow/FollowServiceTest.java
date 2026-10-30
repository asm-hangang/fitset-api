package com.fitset.api.social.follow;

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

import com.fitset.api.social.follow.dto.FollowUserListResponse;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowedEvent;
import com.fitset.core.domain.social.follow.FollowerCount;
import com.fitset.core.domain.social.follow.FollowerCounts;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserReachabilityService userReachabilityService;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks FollowService followService;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    class 사용자는_다른_사용자를_팔로우할_수_있다 {

        @Test
        void 처음_팔로우하면_저장하고_팔로우_이벤트를_발행한다() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(false);
            given(followRepository.save(any(Follow.class))).willAnswer(invocation -> invocation.getArgument(0));

            // when
            followService.createFollow(me, target);

            // then
            verify(followRepository).save(any(Follow.class));
            verify(eventPublisher).publishEvent(any(FollowedEvent.class));
        }

        @Test
        void 이미_팔로우_중이면_다시_저장하지_않는다() {
            // given
            given(followRepository.existsByFollowerIdAndFolloweeId(me, target)).willReturn(true);

            // when
            followService.createFollow(me, target);

            // then
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void 자기_자신이면_FOLLOW_SELF_NOT_ALLOWED_예외() {
            assertThatThrownBy(() -> followService.createFollow(me, me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FOLLOW_SELF_NOT_ALLOWED);
            verify(followRepository, never()).save(any());
        }

        @Test
        void 차단_관계면_팔로우하지_않는다() {
            // given
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userReachabilityService).getReachableProfile(me, target);

            // when & then
            assertThatThrownBy(() -> followService.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(me);

            assertThatThrownBy(() -> followService.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(followRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_팔로우를_취소할_수_있다 {

        @Test
        void 상대가_존재하면_팔로우_관계를_지운다() {
            followService.deleteFollow(me, target);

            verify(userProfileRepository).verifyExistsByUserId(target);
            verify(followRepository).deleteByFollowerIdAndFolloweeId(me, target);
        }

        @Test
        void 상대가_없으면_USER_NOT_FOUND_예외이고_지우지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userProfileRepository).verifyExistsByUserId(target);

            assertThatThrownBy(() -> followService.deleteFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verify(followRepository, never()).deleteByFollowerIdAndFolloweeId(me, target);
        }
    }

    @Nested
    class 사용자는_팔로워_목록을_볼_수_있다 {

        @Test
        void 팔로워가_없으면_빈_목록() {
            // given
            given(followRepository.findFollowerPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, 0, 20);

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 팔로워마다_프로필과_팔로워_수와_내가_팔로우_중인지를_붙인다() {
            // given
            given(followRepository.findFollowerPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(alice, target), new Follow(bob, target)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(UserProfileFixture.profile(bob, "밥"), UserProfileFixture.profile(alice, "앨리스")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(alice, 3L))));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(bob));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, 0, 20);

            // then
            assertThat(response.items())
                    .extracting(FollowUserListResponse.UserResponse::userId, FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount, FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(
                            tuple(alice, "앨리스", 3L, false),
                            tuple(bob, "밥", 0L, true));
            assertThat(response.items()).extracting(FollowUserListResponse.UserResponse::profileImageUrl)
                    .containsOnly(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        void 차단_관계인_사용자는_팔로워_목록에서_뺀다() {
            // given
            given(userReachabilityService.findUnreachableUserIds(me)).willReturn(List.of(bob));
            given(followRepository.findFollowerPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(alice, target)), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice)))
                    .willReturn(new FollowerCounts(List.of()));

            // when
            FollowUserListResponse response = followService.getFollowers(me, target, 0, 20);

            // then
            assertThat(response.items()).extracting(FollowUserListResponse.UserResponse::userId).containsExactly(alice);
        }

        @Test
        void 사용자가_없거나_나와_차단_관계면_USER_NOT_FOUND_예외() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userReachabilityService).getReachableProfile(me, target);

            assertThatThrownBy(() -> followService.getFollowers(me, target, 0, 20))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_팔로잉_목록을_볼_수_있다 {

        @Test
        void 팔로잉이_없으면_빈_목록() {
            // given
            given(followRepository.findFollowingPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, 0, 20);

            // then
            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 팔로잉마다_프로필과_팔로워_수와_내가_팔로우_중인지를_붙인다() {
            // given
            given(followRepository.findFollowingPage(eq(target), any(), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(target, alice), new Follow(target, bob)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스"), UserProfileFixture.profile(bob, "밥")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(bob, 5L))));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, 0, 20);

            // then
            assertThat(response.items())
                    .extracting(FollowUserListResponse.UserResponse::userId, FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount, FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(
                            tuple(alice, "앨리스", 0L, true),
                            tuple(bob, "밥", 5L, false));
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        void 차단_관계인_사용자는_팔로잉_목록에서_뺀다() {
            // given
            given(userReachabilityService.findUnreachableUserIds(me)).willReturn(List.of(bob));
            given(followRepository.findFollowingPage(eq(target), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(target, alice)), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice)))
                    .willReturn(new FollowerCounts(List.of()));

            // when
            FollowUserListResponse response = followService.getFollowings(me, target, 0, 20);

            // then
            assertThat(response.items()).extracting(FollowUserListResponse.UserResponse::userId).containsExactly(alice);
        }

        @Test
        void 사용자가_없거나_나와_차단_관계면_USER_NOT_FOUND_예외() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userReachabilityService).getReachableProfile(me, target);

            assertThatThrownBy(() -> followService.getFollowings(me, target, 0, 20))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
