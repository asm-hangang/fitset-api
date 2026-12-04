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

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.user.service.ProfileService;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("팔로우 파사드")
class FollowFacadeTest {

    @Mock
    FollowService followService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    FollowFacade followFacade;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    @DisplayName("팔로우할 때")
    class CreateFollow {

        @Test
        @DisplayName("새로 팔로우하면 상대 팔로워 수를 하나 늘린다")
        void incrementsFollowerCountOnFirstFollow() {
            given(followService.createFollow(me, target)).willReturn(true);

            followFacade.createFollow(me, target);

            verify(profileService).verifyMyProfileExists(me);
            verify(profileService).verifyExistsByUserId(target);
            verify(profileService).addFollowerCount(target, 1);
        }

        @Test
        @DisplayName("이미 팔로우 중이면 팔로워 수를 바꾸지 않는다")
        void doesNotChangeFollowerCountWhenAlreadyFollowing() {
            given(followService.createFollow(me, target)).willReturn(false);

            followFacade.createFollow(me, target);

            verify(profileService, never()).addFollowerCount(any(), anyLong());
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(profileService)
                    .verifyMyProfileExists(me);

            assertThatThrownBy(() -> followFacade.createFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verifyNoInteractions(followService);
        }
    }

    @Nested
    @DisplayName("팔로우를 취소할 때")
    class DeleteFollow {

        @Test
        @DisplayName("팔로우가 지워졌으면 상대 팔로워 수를 하나 줄인다")
        void decrementsFollowerCountWhenDeleted() {
            given(followService.deleteFollow(me, target)).willReturn(true);

            followFacade.deleteFollow(me, target);

            verify(profileService).verifyExistsByUserId(target);
            verify(profileService).addFollowerCount(target, -1);
        }

        @Test
        @DisplayName("팔로우 중이 아니었으면 팔로워 수를 바꾸지 않는다")
        void doesNotChangeFollowerCountWhenNotFollowing() {
            given(followService.deleteFollow(me, target)).willReturn(false);

            followFacade.deleteFollow(me, target);

            verify(profileService, never()).addFollowerCount(any(), anyLong());
        }

        @Test
        @DisplayName("상대가 없으면 USER_NOT_FOUND 예외가 발생하고 지우지 않는다")
        void userNotFoundAndNotDeleted() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(profileService)
                    .verifyExistsByUserId(target);

            assertThatThrownBy(() -> followFacade.deleteFollow(me, target))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(followService);
        }
    }

    @Nested
    @DisplayName("팔로워 목록을 조회할 때")
    class GetFollowers {

        @Test
        @DisplayName("팔로워마다 프로필과 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesProfileFollowerCountAndFollowing() {
            given(followService.getFollowerPage(me, target, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(alice, target), new Follow(bob, target)), PageRequest.of(0, 20), true));
            given(profileService.getProfilesByUserIds(List.of(alice, bob)))
                    .willReturn(List.of(
                            UserProfileFixture.profile(bob, "바비"),
                            UserProfileFixture.profileWithFollowers(alice, "앨리스", 3L)));
            given(followService.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(bob));

            FollowUserListResponse response = followFacade.getFollowers(me, target, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(
                            FollowUserListResponse.UserResponse::userId,
                            FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount,
                            FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(alice, "앨리스", 3L, false), tuple(bob, "바비", 0L, true));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("팔로잉 목록을 조회할 때")
    class GetFollowings {

        @Test
        @DisplayName("팔로잉마다 프로필과 팔로워 수와 내가 팔로우 중인지를 붙인다")
        void attachesProfileFollowerCountAndFollowing() {
            given(followService.getFollowingPage(me, target, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(target, alice), new Follow(target, bob)), PageRequest.of(0, 20), true));
            given(profileService.getProfilesByUserIds(List.of(alice, bob)))
                    .willReturn(List.of(
                            UserProfileFixture.profile(alice, "앨리스"),
                            UserProfileFixture.profileWithFollowers(bob, "바비", 5L)));
            given(followService.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            FollowUserListResponse response = followFacade.getFollowings(me, target, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(
                            FollowUserListResponse.UserResponse::userId,
                            FollowUserListResponse.UserResponse::nickname,
                            FollowUserListResponse.UserResponse::followerCount,
                            FollowUserListResponse.UserResponse::followedByMe)
                    .containsExactly(tuple(alice, "앨리스", 0L, true), tuple(bob, "바비", 5L, false));
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("팔로워 수를 맞출 때")
    class ReconcileFollowerCounts {

        @Test
        @DisplayName("프로필 서비스에 위임한다")
        void delegatesToProfileService() {
            followFacade.reconcileFollowerCounts();

            verify(profileService).reconcileFollowerCounts();
        }
    }
}
