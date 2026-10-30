package com.fitset.api.ranking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.api.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.api.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.api.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.ranking.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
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
class RankingServiceTest {

    @Mock WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    @Mock WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock RankingAudienceService rankingAudienceService;
    @InjectMocks RankingService rankingService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();

    private void 전체_범위다() {
        given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
    }

    @Nested
    class 사용자는_기간별_볼륨_랭킹을_조회할_수_있다 {

        private WorkoutVolumeRankingResponse 조회(int page, int limit) {
            return rankingService.getWorkoutVolumeRanking(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, page, limit);
        }

        @Test
        void 조회된_차례대로_순번과_프로필이_붙는다() {
            전체_범위다();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = 조회(0, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(1, 2);
            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            전체_범위다();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(
                    List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutVolumeRankingResponse page = 조회(2, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(41);
        }

        @Test
        void 볼륨이_같아도_순위를_묶지_않는다() {
            전체_범위다();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("1080.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            assertThat(조회(0, 20).items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(1, 2);
        }

        @Test
        void 조회된_것이_없으면_빈_목록이다() {
            전체_범위다();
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

    @Nested
    class 사용자는_기간별_볼륨_내_순위를_조회할_수_있다 {

        private MyWorkoutVolumeRankResponse 내_순위() {
            return rankingService.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);
        }

        @Test
        void 앞선_사람_수에_하나를_더한_값이_순위다() {
            전체_범위다();
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), any(), any())).willReturn(3);

            MyWorkoutVolumeRankResponse rank = 내_순위();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.volume()).isEqualByComparingTo("1080.00");
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        void 기간_안_중량_기록이_없으면_순위가_없다() {
            전체_범위다();
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            MyWorkoutVolumeRankResponse rank = 내_순위();

            assertThat(rank.rank()).isNull();
            assertThat(rank.volume()).isEqualByComparingTo("0");
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }

    @Nested
    class 사용자는_기간별_운동시간_랭킹을_조회할_수_있다 {

        private WorkoutDurationRankingResponse 조회(int page, int limit) {
            return rankingService.getWorkoutDurationRanking(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, page, limit);
        }

        @Test
        void 조회된_차례대로_순번과_프로필이_붙는다() {
            전체_범위다();
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(
                            new UserDuration(loginUserId, 5400),
                            new UserDuration(otherUserId, 3600)), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutDurationRankingResponse page = 조회(0, 20);

            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::rank).containsExactly(1, 2);
            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::duration)
                    .containsExactly(5400, 3600);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            전체_범위다();
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(new UserDuration(loginUserId, 1800)), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutDurationRankingResponse page = 조회(2, 20);

            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::rank).containsExactly(41);
            assertThat(page.hasNext()).isFalse();
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 조회(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_기간별_운동시간_내_순위를_조회할_수_있다 {

        private MyWorkoutDurationRankResponse 내_순위() {
            return rankingService.getMyWorkoutDurationRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);
        }

        @Test
        void 앞선_사람_수에_하나를_더한_값이_순위다() {
            전체_범위다();
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutDurationRankingQueryDslRepository.countAhead(eq(loginUserId), eq(5400L), any(), any()))
                    .willReturn(3);

            MyWorkoutDurationRankResponse rank = 내_순위();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.duration()).isEqualTo(5400);
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        void 기간_안_운동_기록이_없으면_순위가_없다() {
            전체_범위다();
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            MyWorkoutDurationRankResponse rank = 내_순위();

            assertThat(rank.rank()).isNull();
            assertThat(rank.duration()).isZero();
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }
}
