package com.fitset.api.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowerCount;
import com.fitset.core.domain.social.follow.FollowerCounts;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.Set;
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
class GetRecommendedUsersUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetRecommendedUsersUseCase getRecommendedUsersUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID popular = UUID.randomUUID();
    private final UUID newcomer = UUID.randomUUID();

    @Nested
    class 사용자는_추천_사용자_목록을_볼_수_있다 {

        @Test
        void 추천할_사용자가_없으면_빈_목록() {
            // given
            given(followRepository.findRecommendedUserIds(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetRecommendedUsersUseCase.Output output =
                    getRecommendedUsersUseCase.execute(new GetRecommendedUsersUseCase.Input(me, 0, 20));

            // then
            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 나와_이미_팔로우한_사용자와_차단_관계인_사용자를_빼고_고른다() {
            // given
            UUID followee = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            given(followRepository.findFolloweeIdsByFollowerId(me)).willReturn(List.of(followee));
            given(userReachabilityService.findUnreachableUserIds(me)).willReturn(List.of(blocked));
            given(followRepository.findRecommendedUserIds(eq(Set.of(me, followee, blocked)), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetRecommendedUsersUseCase.Output output =
                    getRecommendedUsersUseCase.execute(new GetRecommendedUsersUseCase.Input(me, 0, 20));

            // then
            assertThat(output.items()).isEmpty();
        }

        @Test
        void 리포지토리가_고른_팔로워_많은_순서를_그대로_유지하고_팔로우_여부는_모두_거짓() {
            // given
            given(followRepository.findRecommendedUserIds(eq(Set.of(me)), any()))
                    .willReturn(new SliceImpl<>(List.of(popular, newcomer), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(popular, newcomer)))
                    .willReturn(List.of(UserProfileFixture.profile(newcomer, "신입"), UserProfileFixture.profile(popular, "인기인")));
            given(followRepository.countFollowersByUserIdIn(List.of(popular, newcomer)))
                    .willReturn(new FollowerCounts(List.of(new FollowerCount(popular, 120L))));

            // when
            GetRecommendedUsersUseCase.Output output =
                    getRecommendedUsersUseCase.execute(new GetRecommendedUsersUseCase.Input(me, 0, 20));

            // then
            assertThat(output.items())
                    .extracting(GetRecommendedUsersUseCase.Output.User::userId, GetRecommendedUsersUseCase.Output.User::nickname,
                            GetRecommendedUsersUseCase.Output.User::followerCount, GetRecommendedUsersUseCase.Output.User::followedByMe)
                    .containsExactly(
                            tuple(popular, "인기인", 120L, false),
                            tuple(newcomer, "신입", 0L, false));
            assertThat(output.hasNext()).isTrue();
        }
    }
}
