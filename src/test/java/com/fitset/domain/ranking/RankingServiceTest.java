package com.fitset.domain.ranking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.api.dto.MyWorkoutDurationRankResponse;
import com.fitset.api.dto.MyWorkoutVolumeRankResponse;
import com.fitset.api.dto.WorkoutDurationRankingResponse;
import com.fitset.api.dto.WorkoutVolumeRankingResponse;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PaginationResponse;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.math.BigDecimal;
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

    @Mock WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    @Mock WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock RankingAudienceService rankingAudienceService;
    @InjectMocks RankingService rankingService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();

    private void everyoneScope() {
        given(rankingAudienceService.audienceOf(RankingScope.ALL, loginUserId)).willReturn(RankingAudience.everyone());
    }

    @Nested
    @DisplayName("볼륨 랭킹을 조회할 때")
    class GetWorkoutVolumeRanking {

        private WorkoutVolumeRankingResponse getRanking(int page, int limit) {
            return rankingService.getWorkoutVolumeRanking(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, page, limit);
        }

        @Test
        @DisplayName("조회된 차례대로 순번과 프로필이 붙는다")
        void attachesRankAndProfileInOrder() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = getRanking(0, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(1, 2);
            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("다음 페이지는 앞 페이지 다음 번호로 이어진다")
        void continuesRankOnNextPage() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(
                    List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutVolumeRankingResponse page = getRanking(2, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(41);
        }

        @Test
        @DisplayName("볼륨이 같아도 순위를 묶지 않는다")
        void noTiesWhenSameVolume() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("1080.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            assertThat(getRanking(0, 20).items()).extracting(WorkoutVolumeRankingResponse.UserResponse::rank).containsExactly(1, 2);
        }

        @Test
        @DisplayName("조회된 것이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNone() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of());

            assertThat(getRanking(0, 20).items()).isEmpty();
        }

        @Test
        @DisplayName("페이지 크기가 범위를 벗어나면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitOutOfRange() {
            assertThatThrownBy(() -> getRanking(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("볼륨 내 순위를 조회할 때")
    class GetMyWorkoutVolumeRank {

        private MyWorkoutVolumeRankResponse getMyRank() {
            return rankingService.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);
        }

        @Test
        @DisplayName("앞선 사람 수에 하나를 더한 값이 순위다")
        void rankIsAheadCountPlusOne() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), any(), any())).willReturn(3);

            MyWorkoutVolumeRankResponse rank = getMyRank();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.volume()).isEqualByComparingTo("1080.00");
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("기간 안 중량 기록이 없으면 순위가 없다")
        void noRankWhenNoWeightedWorkout() {
            everyoneScope();
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            MyWorkoutVolumeRankResponse rank = getMyRank();

            assertThat(rank.rank()).isNull();
            assertThat(rank.volume()).isEqualByComparingTo("0");
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }

    @Nested
    @DisplayName("운동 시간 랭킹을 조회할 때")
    class GetWorkoutDurationRanking {

        private WorkoutDurationRankingResponse getRanking(int page, int limit) {
            return rankingService.getWorkoutDurationRanking(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, page, limit);
        }

        @Test
        @DisplayName("조회된 차례대로 순번과 프로필이 붙는다")
        void attachesRankAndProfileInOrder() {
            everyoneScope();
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(
                            new UserDuration(loginUserId, 5400),
                            new UserDuration(otherUserId, 3600)), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutDurationRankingResponse page = getRanking(0, 20);

            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::rank).containsExactly(1, 2);
            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::duration)
                    .containsExactly(5400, 3600);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("다음 페이지는 앞 페이지 다음 번호로 이어진다")
        void continuesRankOnNextPage() {
            everyoneScope();
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(new PaginationResponse<>(List.of(new UserDuration(loginUserId, 1800)), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutDurationRankingResponse page = getRanking(2, 20);

            assertThat(page.items()).extracting(WorkoutDurationRankingResponse.UserResponse::rank).containsExactly(41);
            assertThat(page.hasNext()).isFalse();
        }

        @Test
        @DisplayName("페이지 크기가 범위를 벗어나면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitOutOfRange() {
            assertThatThrownBy(() -> getRanking(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("운동 시간 내 순위를 조회할 때")
    class GetMyWorkoutDurationRank {

        private MyWorkoutDurationRankResponse getMyRank() {
            return rankingService.getMyWorkoutDurationRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);
        }

        @Test
        @DisplayName("앞선 사람 수에 하나를 더한 값이 순위다")
        void rankIsAheadCountPlusOne() {
            everyoneScope();
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);
            given(workoutDurationRankingQueryDslRepository.countAhead(eq(loginUserId), eq(5400L), any(), any()))
                    .willReturn(3);

            MyWorkoutDurationRankResponse rank = getMyRank();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.duration()).isEqualTo(5400);
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("기간 안 운동 기록이 없으면 순위가 없다")
        void noRankWhenNoWorkout() {
            everyoneScope();
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any())).willReturn(10);

            MyWorkoutDurationRankResponse rank = getMyRank();

            assertThat(rank.rank()).isNull();
            assertThat(rank.duration()).isZero();
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }
}
