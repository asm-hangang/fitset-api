package com.fitset.api.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowerCount;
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
class GetUsersUseCaseTest {

    @Mock UserProfileRepository userProfileRepository;
    @Mock FollowRepository followRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetUsersUseCase getUsersUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    class 사용자는_닉네임으로_다른_사용자를_검색할_수_있다 {

        @Test
        void 닉네임이_비어_있으면_INVALID_REQUEST_예외() {
            GetUsersUseCase.Input input = new GetUsersUseCase.Input(me, "   ", 0, 20);

            assertThatThrownBy(() -> getUsersUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verifyNoInteractions(userProfileRepository, followRepository);
        }

        @Test
        void 앞뒤_공백을_지운_닉네임으로_검색하고_결과가_없으면_빈_목록() {
            // given
            given(userProfileRepository.findPageByNicknameContaining(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetUsersUseCase.Output output = getUsersUseCase.execute(new GetUsersUseCase.Input(me, "  헬창 ", 0, 20));

            // then
            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 검색된_사용자마다_팔로워_수와_내가_팔로우_중인지를_붙인다() {
            // given
            given(userProfileRepository.findPageByNicknameContaining(eq("헬창"), eq(me), eq(List.of()), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(UserProfileFixture.profile(alice, "헬창러"), UserProfileFixture.profile(bob, "헬창왕")),
                            PageRequest.of(0, 20), true));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(new FollowerCount(bob, 7L)));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(alice));

            // when
            GetUsersUseCase.Output output = getUsersUseCase.execute(new GetUsersUseCase.Input(me, "헬창", 0, 20));

            // then
            assertThat(output.items())
                    .extracting(GetUsersUseCase.Output.User::userId, GetUsersUseCase.Output.User::nickname,
                            GetUsersUseCase.Output.User::followerCount, GetUsersUseCase.Output.User::followedByMe)
                    .containsExactly(
                            tuple(alice, "헬창러", 0L, true),
                            tuple(bob, "헬창왕", 7L, false));
            assertThat(output.hasNext()).isTrue();
        }
    }
}
