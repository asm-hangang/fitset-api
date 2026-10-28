package com.fitset.api.ranking.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetMyWorkoutDurationRankUseCaseTest {

    @Mock
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @Mock
    RankingAudienceService rankingAudienceService;

    @InjectMocks
    GetMyWorkoutDurationRankUseCase getMyWorkoutDurationRankUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
    }

    private GetMyWorkoutDurationRankUseCase.Output 내_순위() {
        return getMyWorkoutDurationRankUseCase.execute(
                new GetMyWorkoutDurationRankUseCase.Input(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL));
    }

    @Nested
    class 사용자는_기간별_운동시간_내_순위를_조회할_수_있다 {

        @Test
        void 앞선_사람_수에_하나를_더한_값이_순위다() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutDurationRankingQueryDslRepository.countAhead(eq(loginUserId), eq(5400L), any(), any()))
                    .willReturn(3);

            GetMyWorkoutDurationRankUseCase.Output rank = 내_순위();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.duration()).isEqualTo(5400);
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        void 기간_안_운동_기록이_없으면_순위가_없다() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            GetMyWorkoutDurationRankUseCase.Output rank = 내_순위();

            assertThat(rank.rank()).isNull();
            assertThat(rank.duration()).isZero();
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }
}
