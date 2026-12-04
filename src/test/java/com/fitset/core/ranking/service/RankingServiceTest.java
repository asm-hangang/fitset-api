package com.fitset.core.ranking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingPeriod;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("랭킹 서비스")
class RankingServiceTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @InjectMocks
    RankingService rankingService;

    private final UUID loginUserId = UUID.randomUUID();
    private final RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, Instant.now());
    private final RankingAudience audience = RankingAudience.everyone();

    @Nested
    @DisplayName("볼륨 내 순위를 DB 에서 계산할 때")
    class GetVolumeStanding {

        @Test
        @DisplayName("앞선 사람 수에 하나를 더한 값이 순위다")
        void rankIsAheadCountPlusOne() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(window, audience))
                    .willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), eq(window), eq(audience)))
                    .willReturn(3);

            RankingStanding standing = rankingService.getVolumeStanding(loginUserId, window, audience);

            assertThat(standing).isEqualTo(RankingStanding.ranked(108000L, 4, 10));
        }

        @Test
        @DisplayName("기간 안 중량 기록이 없으면 순위가 없다")
        void unrankedWhenNoWeightedWorkout() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window))
                    .willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(window, audience))
                    .willReturn(10);

            RankingStanding standing = rankingService.getVolumeStanding(loginUserId, window, audience);

            assertThat(standing).isEqualTo(RankingStanding.unranked(10));
        }
    }

    @Nested
    @DisplayName("운동 시간 내 순위를 DB 에서 계산할 때")
    class GetDurationStanding {

        @Test
        @DisplayName("앞선 사람 수에 하나를 더한 값이 순위다")
        void rankIsAheadCountPlusOne() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(window, audience))
                    .willReturn(10);
            given(workoutDurationRankingQueryDslRepository.countAhead(loginUserId, 5400L, window, audience))
                    .willReturn(3);

            RankingStanding standing = rankingService.getDurationStanding(loginUserId, window, audience);

            assertThat(standing).isEqualTo(RankingStanding.ranked(5400L, 4, 10));
        }

        @Test
        @DisplayName("기간 안 운동 기록이 없으면 순위가 없다")
        void unrankedWhenNoWorkout() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window))
                    .willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(window, audience))
                    .willReturn(10);

            RankingStanding standing = rankingService.getDurationStanding(loginUserId, window, audience);

            assertThat(standing).isEqualTo(RankingStanding.unranked(10));
        }
    }

    @Nested
    @DisplayName("보드용 점수와 엔트리를 읽을 때")
    class BoardEntries {

        @Test
        @DisplayName("볼륨 점수는 소수 둘째 자리를 정수로 변환하고 기록이 없으면 null 이다")
        void convertsVolumeScoreOrReturnsNull() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window))
                    .willReturn(new BigDecimal("1080.50"));

            assertThat(rankingService.findVolumeScore(loginUserId, window)).isEqualTo(108050L);

            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window))
                    .willReturn(null);

            assertThat(rankingService.findVolumeScore(loginUserId, window)).isNull();
        }

        @Test
        @DisplayName("전체 볼륨·운동 시간 집계를 보드 엔트리로 변환한다")
        void convertsAllEntries() {
            given(workoutVolumeRankingQueryDslRepository.findAll(window))
                    .willReturn(List.of(new UserVolume(loginUserId, new BigDecimal("1080.50"))));
            given(workoutDurationRankingQueryDslRepository.findAll(window))
                    .willReturn(List.of(new UserDuration(loginUserId, 3600)));

            assertThat(rankingService.findAllVolumeEntries(window))
                    .containsExactly(new RankingEntry(loginUserId, 108050L));
            assertThat(rankingService.findAllDurationEntries(window))
                    .containsExactly(new RankingEntry(loginUserId, 3600L));
        }
    }
}
