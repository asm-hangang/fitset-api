package com.fitset.api.social.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.social.service.SocialUserService;
import com.fitset.api.social.usecase.output.FollowUserOutput;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.Follow;
import com.fitset.core.domain.social.FollowerCount;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
class GetFollowersUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock SocialUserService socialUserService;
    @InjectMocks GetFollowersUseCase getFollowersUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Nested
    class 사용자는_팔로워_목록을_볼_수_있다 {

        @Test
        void 팔로워가_없으면_빈_목록() {
            // given
            given(followRepository.findFollowerPage(eq(owner), any()))
                    .willReturn(new SliceImpl<>(List.of(), PageRequest.of(0, 20), false));

            // when
            GetFollowersUseCase.Output output =
                    getFollowersUseCase.execute(new GetFollowersUseCase.Input(me, owner, 0, 20));

            // then
            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 팔로워마다_프로필과_팔로워_수와_내가_팔로우_중인지를_붙인다() {
            // given
            given(followRepository.findFollowerPage(eq(owner), any()))
                    .willReturn(new SliceImpl<>(
                            List.of(new Follow(alice, owner), new Follow(bob, owner)), PageRequest.of(0, 20), true));
            given(userProfileRepository.findAllByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(UserProfileFixture.profile(bob, "밥"), UserProfileFixture.profile(alice, "앨리스")));
            given(followRepository.countFollowersByUserIdIn(List.of(alice, bob)))
                    .willReturn(List.of(new FollowerCount(alice, 3L)));
            given(followRepository.findFolloweeIdsFollowedBy(me, List.of(alice, bob)))
                    .willReturn(List.of(bob));

            // when
            GetFollowersUseCase.Output output =
                    getFollowersUseCase.execute(new GetFollowersUseCase.Input(me, owner, 0, 20));

            // then
            assertThat(output.items())
                    .extracting(FollowUserOutput::userId, FollowUserOutput::nickname,
                            FollowUserOutput::followerCount, FollowUserOutput::followedByMe)
                    .containsExactly(
                            tuple(alice, "앨리스", 3L, false),
                            tuple(bob, "밥", 0L, true));
            assertThat(output.items()).extracting(FollowUserOutput::profileImageUrl)
                    .containsOnly(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(output.hasNext()).isTrue();
        }
    }
}
