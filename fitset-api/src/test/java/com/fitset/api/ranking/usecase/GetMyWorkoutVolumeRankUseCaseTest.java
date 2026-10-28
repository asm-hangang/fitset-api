package com.fitset.api.ranking.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetMyWorkoutVolumeRankUseCaseTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    RankingAudienceService rankingAudienceService;

    @InjectMocks
    GetMyWorkoutVolumeRankUseCase getMyWorkoutVolumeRankUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
    }

    private GetMyWorkoutVolumeRankUseCase.Output 내_순위() {
        return getMyWorkoutVolumeRankUseCase.execute(
                new GetMyWorkoutVolumeRankUseCase.Input(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL));
    }

    @Nested
    class 사용자는_기간별_볼륨_내_순위를_조회할_수_있다 {

        @Test
        void 앞선_사람_수에_하나를_더한_값이_순위다() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), any(), any())).willReturn(3);

            GetMyWorkoutVolumeRankUseCase.Output rank = 내_순위();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.volume()).isEqualByComparingTo("1080.00");
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        void 기간_안_중량_기록이_없으면_순위가_없다() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            GetMyWorkoutVolumeRankUseCase.Output rank = 내_순위();

            assertThat(rank.rank()).isNull();
            assertThat(rank.volume()).isEqualByComparingTo("0");
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }
}
