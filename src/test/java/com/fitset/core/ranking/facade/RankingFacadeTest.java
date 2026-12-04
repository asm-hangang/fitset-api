package com.fitset.core.ranking.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingPeriod;
import com.fitset.core.ranking.domain.RankingScope;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.core.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.core.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.core.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.core.ranking.service.RankingBoardService;
import com.fitset.core.ranking.service.RankingService;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("랭킹 파사드")
class RankingFacadeTest {

    @Mock
    RankingService rankingService;

    @Mock
    RankingBoardService rankingBoardService;

    @Mock
    FollowService followService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    RankingFacade rankingFacade;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("볼륨 랭킹을 조회할 때")
    class GetWorkoutVolumeRanking {

        private WorkoutVolumeRankingResponse getRanking(int page, int limit) {
            return rankingFacade.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(page, limit));
        }

        @Test
        @DisplayName("보드가 없으면 DB 에서 조회하고 차례대로 순번과 프로필을 붙인다")
        void fallsBackToDbAndAttachesRankAndProfileInOrder() {
            given(rankingBoardService.findVolumePage(any(), any(), any())).willReturn(Optional.empty());
            given(rankingService.getVolumePage(any(), any(), any()))
                    .willReturn(sliceOf(
                            List.of(
                                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                                    new UserVolume(otherUserId, new BigDecimal("1080.00"))),
                            true));
            given(profileService.getProfilesByUserIds(List.of(loginUserId, otherUserId)))
                    .willReturn(List.of(
                            UserProfileFixture.profile(loginUserId, "일등"),
                            UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = getRanking(0, 20);

            assertThat(page.items())
                    .extracting(WorkoutVolumeRankingResponse.UserResponse::rank)
                    .containsExactly(1, 2);
            assertThat(page.items())
                    .extracting(WorkoutVolumeRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("보드가 있으면 보드에서 읽고 DB 집계를 쓰지 않는다")
        void readsFromBoardWithoutDbQuery() {
            given(rankingBoardService.findVolumePage(any(), any(), any()))
                    .willReturn(Optional.of(
                            sliceOf(List.of(new UserVolume(otherUserId, new BigDecimal("1080.00"))), false)));
            given(profileService.getProfilesByUserIds(List.of(otherUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = getRanking(1, 20);

            assertThat(page.items())
                    .extracting(
                            WorkoutVolumeRankingResponse.UserResponse::rank,
                            WorkoutVolumeRankingResponse.UserResponse::volume)
                    .containsExactly(tuple(21, new BigDecimal("1080.00")));
            then(rankingService).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("전체 범위면 팔로잉을 읽지 않고 팔로잉 범위면 팔로잉 목록을 대상에 넣는다")
        void resolvesAudienceByScope() {
            given(rankingBoardService.findVolumePage(any(), any(), any())).willReturn(Optional.empty());
            given(rankingService.getVolumePage(any(), any(), any())).willReturn(sliceOf(List.of(), false));

            rankingFacade.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));
            then(followService).shouldHaveNoInteractions();
            then(rankingService).should().getVolumePage(any(), eq(RankingAudience.everyone()), any());

            given(followService.findFolloweeIdsByFollowerId(loginUserId)).willReturn(List.of(otherUserId));
            rankingFacade.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.FOLLOWING, PageQuery.of(0, 20));
            then(rankingService)
                    .should()
                    .getVolumePage(any(), eq(RankingAudience.followingOf(loginUserId, List.of(otherUserId))), any());
        }
    }

    @Nested
    @DisplayName("운동 시간 랭킹을 조회할 때")
    class GetWorkoutDurationRanking {

        @Test
        @DisplayName("프로필이 먼저 지워진 사용자는 목록에서 뺀다")
        void skipsUserWithoutProfile() {
            given(rankingBoardService.findDurationPage(any(), any(), any()))
                    .willReturn(Optional.of(sliceOf(
                            List.of(new UserDuration(otherUserId, 7200), new UserDuration(loginUserId, 3600)), false)));
            given(profileService.getProfilesByUserIds(List.of(otherUserId, loginUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId, "본인")));

            WorkoutDurationRankingResponse page = rankingFacade.getWorkoutDurationRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));

            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::userId)
                    .containsExactly(loginUserId);
        }
    }

    @Nested
    @DisplayName("내 순위를 조회할 때")
    class GetMyRank {

        @Test
        @DisplayName("보드에 있으면 보드 결과를 쓰고 DB 집계를 쓰지 않는다")
        void readsMyVolumeRankFromBoard() {
            given(rankingBoardService.findStanding(eq(RankingBoard.WORKOUT_VOLUME), any(), any(), eq(loginUserId)))
                    .willReturn(Optional.of(RankingStanding.ranked(250050L, 5, 30)));

            MyWorkoutVolumeRankResponse response =
                    rankingFacade.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);

            assertThat(response.rank()).isEqualTo(5);
            assertThat(response.volume()).isEqualByComparingTo("2500.50");
            assertThat(response.participantCount()).isEqualTo(30);
            then(rankingService).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("보드가 없으면 DB 에서 운동 시간 내 순위를 조회한다")
        void fallsBackToDbForDurationRank() {
            given(rankingBoardService.findStanding(eq(RankingBoard.WORKOUT_DURATION), any(), any(), eq(loginUserId)))
                    .willReturn(Optional.empty());
            given(rankingService.getDurationStanding(eq(loginUserId), any(), any()))
                    .willReturn(RankingStanding.unranked(7));

            MyWorkoutDurationRankResponse response =
                    rankingFacade.getMyWorkoutDurationRank(loginUserId, RankingPeriod.MONTHLY, RankingScope.ALL);

            assertThat(response.rank()).isNull();
            assertThat(response.duration()).isZero();
            assertThat(response.participantCount()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("보드를 갱신하거나 다시 만들 때")
    class UpdateAndRebuildBoards {

        @Test
        @DisplayName("기록이 바뀌면 주간·월간 점수를 읽어 보드에 반영한다")
        void updatesBothBoardsForAllWindows() {
            given(rankingService.findVolumeScore(eq(userId), any())).willReturn(108050L);
            given(rankingService.findDurationScore(eq(userId), any())).willReturn(3600L);

            rankingFacade.updateBoards(userId);

            then(rankingBoardService)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(108050L));
            then(rankingBoardService)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(3600L));
        }

        @Test
        @DisplayName("보드를 다시 만들면 주간·월간 전체 집계를 보드에 덮어쓴다")
        void rebuildsBothBoardsForAllWindows() {
            List<RankingEntry> volumeEntries = List.of(new RankingEntry(userId, 108050L));
            List<RankingEntry> durationEntries = List.of(new RankingEntry(userId, 3600L));
            given(rankingService.findAllVolumeEntries(any())).willReturn(volumeEntries);
            given(rankingService.findAllDurationEntries(any())).willReturn(durationEntries);

            rankingFacade.rebuildBoards();

            then(rankingBoardService)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(volumeEntries));
            then(rankingBoardService)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_DURATION), any(), eq(durationEntries));
        }
    }

    private static <T> Slice<T> sliceOf(List<T> items, boolean hasNext) {
        return new SliceImpl<>(items, PageRequest.of(0, 20), hasNext);
    }
}
