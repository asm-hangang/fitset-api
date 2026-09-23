package com.fitset.ranking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.ranking.dao.WorkoutVolumeRankingDao;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.social.repository.FollowRepository;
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
class WorkoutVolumeRankingServiceTest {

    @Mock
    WorkoutVolumeRankingDao workoutVolumeRankingDao;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    FollowRepository followRepository;

    @InjectMocks
    WorkoutVolumeRankingService service;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_기간별_볼륨_랭킹을_조회할_수_있다 {

        @Test
        void 조회된_차례대로_순번과_프로필이_붙는다() {
            UUID otherUserId = UUID.randomUUID();
            given(workoutVolumeRankingDao.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(List.of(
                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                    new UserVolume(otherUserId, new BigDecimal("1080.00"))), true));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of(
                    UserProfileFixture.profile(loginUserId, "일등"),
                    UserProfileFixture.profile(otherUserId, "이등")));

            PaginationResponse<WorkoutVolumeRankingResponse> page =
                    service.getWorkoutVolumeRanking(UUID.randomUUID(), RankingPeriod.WEEKLY, RankingScope.ALL, 0, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse::rank).containsExactly(1, 2);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 다음_페이지는_앞_페이지_다음_번호로_이어진다() {
            given(workoutVolumeRankingDao.findPage(any(), any(), any())).willReturn(new PaginationResponse<>(
                    List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            PaginationResponse<WorkoutVolumeRankingResponse> page =
                    service.getWorkoutVolumeRanking(UUID.randomUUID(), RankingPeriod.WEEKLY, RankingScope.ALL, 2, 20);

            assertThat(page.items()).extracting(WorkoutVolumeRankingResponse::rank).containsExactly(41);
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> service.getWorkoutVolumeRanking(UUID.randomUUID(), RankingPeriod.WEEKLY, RankingScope.ALL, 0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_기간별_볼륨_내_순위를_조회할_수_있다 {

        @Test
        void 앞선_사람_수에_하나를_더한_값이_순위다() {
            given(workoutVolumeRankingDao.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingDao.countParticipants(any(), any())).willReturn(10);
            given(workoutVolumeRankingDao.countAhead(eq(loginUserId), any(), any(), any())).willReturn(3);

            MyWorkoutVolumeRankResponse rank = service.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.volume()).isEqualByComparingTo("1080.00");
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        void 기간_안_중량_기록이_없으면_순위가_없다() {
            given(workoutVolumeRankingDao.findVolumeOwnedBy(eq(loginUserId), any())).willReturn(null);
            given(workoutVolumeRankingDao.countParticipants(any(), any())).willReturn(10);

            MyWorkoutVolumeRankResponse rank = service.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);

            assertThat(rank.rank()).isNull();
            assertThat(rank.volume()).isEqualByComparingTo("0");
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }
}
