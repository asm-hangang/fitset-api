package com.fitset.api.ranking.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
    RankingAudienceService rankingAudienceService;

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
            given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            GetWorkoutVolumeRankingUseCase.Output page = 조회(0, 20);

            assertThat(page.items()).extracting(GetWorkoutVolumeRankingUseCase.Output.User::rank).containsExactly(1, 2);
            assertThat(page.items()).extracting(GetWorkoutVolumeRankingUseCase.Output.User::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(
                    List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            GetWorkoutVolumeRankingUseCase.Output page = 조회(2, 20);

            assertThat(page.items()).extracting(GetWorkoutVolumeRankingUseCase.Output.User::rank).containsExactly(41);
        }

        @Test
        void 볼륨이_같아도_순위를_묶지_않는다() {
            UUID otherUserId = UUID.randomUUID();
            given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("1080.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            assertThat(조회(0, 20).items()).extracting(GetWorkoutVolumeRankingUseCase.Output.User::rank).containsExactly(1, 2);
        }

        @Test
        void 조회된_것이_없으면_빈_목록이다() {
            given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of());

            assertThat(조회(0, 20).items()).isEmpty();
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
