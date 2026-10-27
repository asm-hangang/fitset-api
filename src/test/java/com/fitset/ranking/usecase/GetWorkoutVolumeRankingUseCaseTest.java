package com.fitset.ranking.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.ranking.service.RankingService;
import com.fitset.ranking.usecase.output.WorkoutVolumeRankOutput;
import com.fitset.user.repository.UserProfileRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetWorkoutVolumeRankingUseCaseTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    RankingService rankingService;

    @InjectMocks
    GetWorkoutVolumeRankingUseCase getWorkoutVolumeRankingUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    private GetWorkoutVolumeRankingUseCase.Output 조회(int page, int limit) {
        return getWorkoutVolumeRankingUseCase.execute(
                new GetWorkoutVolumeRankingUseCase.Input(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, page, limit));
    }

    @Nested
    class 사용자는_기간별_볼륨_랭킹을_조회할_수_있다 {

        @Test
        void 조회된_차례대로_순번과_프로필이_붙는다() {
            UUID otherUserId = UUID.randomUUID();
            given(rankingService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            GetWorkoutVolumeRankingUseCase.Output page = 조회(0, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankOutput::rank).containsExactly(1, 2);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            given(rankingService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(
                    List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            GetWorkoutVolumeRankingUseCase.Output page = 조회(2, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankOutput::rank).containsExactly(41);
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 조회(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
