package com.fitset.api.social.follow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class GetFollowingsUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetFollowingsUseCase getFollowingsUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    class 사용자는_팔로잉_목록을_볼_수_있다 {

        @Test
        void 팔로잉이_없으면_빈_목록() {
            // given
            given(followRepository.findFollowingPage(eq(owner), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetFollowingsUseCase.Output output =
                    getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(me, owner, 0, 20));

            // then
            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 팔로잉마다_프로필과_팔로워_수와_내가_팔로우_중인지를_붙인다() {
            // given
            given(followRepository.findFollowingPage(eq(owner), any(), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(owner, alice), new Follow(owner, bob)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스"), UserProfileFixture.profile(bob, "밥")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(bob, 5L))));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            GetFollowingsUseCase.Output output =
                    getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(me, owner, 0, 20));

            // then
            assertThat(output.items())
                    .extracting(GetFollowingsUseCase.Output.User::userId, GetFollowingsUseCase.Output.User::nickname,
                            GetFollowingsUseCase.Output.User::followerCount, GetFollowingsUseCase.Output.User::followedByMe)
                    .containsExactly(
                            tuple(alice, "앨리스", 0L, true),
                            tuple(bob, "밥", 5L, false));
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void 차단_관계인_사용자는_팔로잉_목록에서_뺀다() {
            // given
            given(userReachabilityService.findUnreachableUserIds(me)).willReturn(List.of(bob));
            given(followRepository.findFollowingPage(eq(owner), eq(List.of(bob)), any()))
                    .willReturn(new SliceImpl<>(List.of(new Follow(owner, alice)), PageRequest.of(0, 20), false));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice)))
                    .willReturn(List.of(UserProfileFixture.profile(alice, "앨리스")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice)))
                    .willReturn(new FollowerCounts(List.of()));

            // when
            GetFollowingsUseCase.Output output =
                    getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(me, owner, 0, 20));

            // then
            assertThat(output.items()).extracting(GetFollowingsUseCase.Output.User::userId).containsExactly(alice);
        }

        @Test
        void 사용자가_없거나_나와_차단_관계면_USER_NOT_FOUND_예외() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND))
                    .given(userReachabilityService).getReachableProfile(me, owner);

            assertThatThrownBy(() -> getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(me, owner, 0, 20)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
