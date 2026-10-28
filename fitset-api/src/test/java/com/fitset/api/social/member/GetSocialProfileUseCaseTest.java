package com.fitset.api.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetSocialProfileUseCaseTest {

    @Mock FollowRepository followRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetSocialProfileUseCase getSocialProfileUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Nested
    class 사용자는_다른_사용자의_프로필을_볼_수_있다 {

        @Test
        void 프로필과_운동_횟수_팔로우_수_내_팔로우_여부를_모아_준다() {
            // given
            given(userReachabilityService.getReachableProfile(me, other))
                    .willReturn(UserProfileFixture.profile(other, "헬창"));
            given(workoutRepository.findStartedAtByUserId(other))
                    .willReturn(List.of(Instant.parse("2026-06-17T09:00:00Z"), Instant.parse("2026-06-10T09:00:00Z")));
            given(followRepository.countByFolloweeId(other)).willReturn(12L);
            given(followRepository.countByFollowerId(other)).willReturn(3L);
            given(followRepository.existsByFollowerIdAndFolloweeId(me, other)).willReturn(true);

            // when
            GetSocialProfileUseCase.Output output =
                    getSocialProfileUseCase.execute(new GetSocialProfileUseCase.Input(me, other));

            // then
            assertThat(output.userId()).isEqualTo(other);
            assertThat(output.nickname()).isEqualTo("헬창");
            assertThat(output.workoutCount()).isEqualTo(2L);
            assertThat(output.followerCount()).isEqualTo(12L);
            assertThat(output.followingCount()).isEqualTo(3L);
            assertThat(output.followedByMe()).isTrue();
        }
    }
}
