package com.fitset.api.social.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GetSocialProfileUseCaseTest {

    // KST 2026-07-03(금) 18:00. 이번 주 월요일은 6/29, 지난주 월요일은 6/22 다.
    private static final Instant NOW = Instant.parse("2026-07-03T09:00:00Z");

    private static GetSocialProfileUseCase.Output profileWith(String... workoutStartedAts) {
        List<Instant> startedAts = List.of(workoutStartedAts).stream().map(Instant::parse).toList();
        return GetSocialProfileUseCase.Output.of(
                UserProfileFixture.profile(UUID.randomUUID()), startedAts, NOW, 0, 0, false);
    }

    @Nested
    class 사용자는_몇_주_연속_운동했는지_볼_수_있다 {

        @Test
        void 이번_주부터_거슬러_운동한_주가_이어진_만큼_센다() {
            GetSocialProfileUseCase.Output response = profileWith(
                    "2026-07-01T09:00:00Z", "2026-06-24T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(response.weeklyStreak()).isEqualTo(3);
        }

        @Test
        void 이번_주에_아직_운동이_없으면_지난주부터_센다() {
            GetSocialProfileUseCase.Output response = profileWith("2026-06-24T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(response.weeklyStreak()).isEqualTo(2);
        }

        @Test
        void 운동이_없는_주가_있으면_그_앞은_세지_않는다() {
            GetSocialProfileUseCase.Output response = profileWith("2026-07-01T09:00:00Z", "2026-06-17T09:00:00Z");

            assertThat(response.weeklyStreak()).isEqualTo(1);
        }

        @Test
        void 이번_주와_지난주_모두_운동이_없으면_0() {
            GetSocialProfileUseCase.Output response = profileWith("2026-06-17T09:00:00Z");

            assertThat(response.weeklyStreak()).isZero();
        }

        @Test
        void 한_주에_여러_번_운동해도_한_주로_센다() {
            GetSocialProfileUseCase.Output response = profileWith(
                    "2026-06-29T09:00:00Z", "2026-07-01T09:00:00Z", "2026-07-03T08:00:00Z");

            assertThat(response.weeklyStreak()).isEqualTo(1);
            assertThat(response.workoutCount()).isEqualTo(3);
        }

        @Test
        void UTC_로_일요일이어도_KST_로_월요일이면_이번_주로_센다() {
            GetSocialProfileUseCase.Output response = profileWith("2026-06-28T15:30:00Z", "2026-06-24T09:00:00Z");

            assertThat(response.weeklyStreak()).isEqualTo(2);
        }
    }
}
