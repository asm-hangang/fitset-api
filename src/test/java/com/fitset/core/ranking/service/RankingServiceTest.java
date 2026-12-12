package com.fitset.core.ranking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import com.fitset.core.ranking.cache.RedisRankingBoardCache;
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
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("랭킹 서비스")
class RankingServiceTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @Mock
    RedisRankingBoardCache redisRankingBoardCache;

    @Mock
    FollowRepository followRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Spy
    Clock clock = Clock.fixed(Instant.parse("2026-07-03T09:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    RankingService rankingService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private void boardMissing(RankingBoard board) {
        given(redisRankingBoardCache.findPage(eq(board), any(), any(), any())).willReturn(Optional.empty());
    }

    private void standingMissing(RankingBoard board) {
        given(redisRankingBoardCache.findStanding(eq(board), any(), any(), eq(loginUserId)))
                .willReturn(Optional.empty());
    }

    @Nested
    @DisplayName("볼륨 랭킹을 조회할 때")
    class GetWorkoutVolumeRanking {

        private WorkoutVolumeRankingResponse getRanking(int page, int limit) {
            return rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(page, limit));
        }

        @Test
        @DisplayName("보드가 없으면 DB 에서 조회하고 차례대로 순번과 프로필을 붙인다")
        void fallsBackToDbAndAttachesRankAndProfileInOrder() {
            boardMissing(RankingBoard.WORKOUT_VOLUME);
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(
                            List.of(
                                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                                    new UserVolume(otherUserId, new BigDecimal("1080.00"))),
                            true));
            given(userProfileRepository.findAllByUserIdIn(List.of(loginUserId, otherUserId)))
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
            given(redisRankingBoardCache.findPage(eq(RankingBoard.WORKOUT_VOLUME), any(), any(), any()))
                    .willReturn(Optional.of(sliceOf(List.of(new RankingEntry(otherUserId, 108000L)), false)));
            given(userProfileRepository.findAllByUserIdIn(List.of(otherUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = getRanking(1, 20);

            assertThat(page.items())
                    .extracting(
                            WorkoutVolumeRankingResponse.UserResponse::rank,
                            WorkoutVolumeRankingResponse.UserResponse::volume)
                    .containsExactly(tuple(21, new BigDecimal("1080.00")));
            then(workoutVolumeRankingQueryDslRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("전체 범위면 팔로잉을 읽지 않고 팔로잉 범위면 팔로잉 목록을 대상에 넣는다")
        void resolvesAudienceByScope() {
            boardMissing(RankingBoard.WORKOUT_VOLUME);
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(), false));

            rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));
            then(followRepository).shouldHaveNoInteractions();
            then(workoutVolumeRankingQueryDslRepository)
                    .should()
                    .findPage(any(), eq(RankingAudience.everyone()), any());

            given(followRepository.findFolloweeIdsByFollowerId(loginUserId)).willReturn(List.of(otherUserId));
            rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.FOLLOWING, PageQuery.of(0, 20));
            then(workoutVolumeRankingQueryDslRepository)
                    .should()
                    .findPage(any(), eq(RankingAudience.followingOf(loginUserId, List.of(otherUserId))), any());
        }
    }

    @Nested
    @DisplayName("운동 시간 랭킹을 조회할 때")
    class GetWorkoutDurationRanking {

        @Test
        @DisplayName("프로필이 먼저 지워진 사용자는 목록에서 뺀다")
        void skipsUserWithoutProfile() {
            given(redisRankingBoardCache.findPage(eq(RankingBoard.WORKOUT_DURATION), any(), any(), any()))
                    .willReturn(Optional.of(sliceOf(
                            List.of(new RankingEntry(otherUserId, 7200L), new RankingEntry(loginUserId, 3600L)),
                            false)));
            given(userProfileRepository.findAllByUserIdIn(List.of(otherUserId, loginUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId, "본인")));

            WorkoutDurationRankingResponse page = rankingService.getWorkoutDurationRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));

            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::userId)
                    .containsExactly(loginUserId);
        }
    }

    @Nested
    @DisplayName("볼륨 내 순위를 조회할 때")
    class GetMyWorkoutVolumeRank {

        private MyWorkoutVolumeRankResponse getMyRank() {
            return rankingService.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);
        }

        @Test
        @DisplayName("보드에 있으면 보드 결과를 쓰고 DB 집계를 쓰지 않는다")
        void readsMyVolumeRankFromBoard() {
            given(redisRankingBoardCache.findStanding(eq(RankingBoard.WORKOUT_VOLUME), any(), any(), eq(loginUserId)))
                    .willReturn(Optional.of(RankingStanding.ranked(250050L, 5, 30)));

            MyWorkoutVolumeRankResponse response = getMyRank();

            assertThat(response.rank()).isEqualTo(5);
            assertThat(response.volume()).isEqualByComparingTo("2500.50");
            assertThat(response.participantCount()).isEqualTo(30);
            then(workoutVolumeRankingQueryDslRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("보드가 없으면 DB 에서 앞선 사람 수에 하나를 더한 값을 순위로 돌려준다")
        void rankIsAheadCountPlusOne() {
            standingMissing(RankingBoard.WORKOUT_VOLUME);
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), any(), any()))
                    .willReturn(3);

            MyWorkoutVolumeRankResponse response = getMyRank();

            assertThat(response.rank()).isEqualTo(4);
            assertThat(response.volume()).isEqualByComparingTo("1080.00");
            assertThat(response.participantCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("기간 안 중량 기록이 없으면 순위가 없다")
        void unrankedWhenNoWeightedWorkout() {
            standingMissing(RankingBoard.WORKOUT_VOLUME);
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);

            MyWorkoutVolumeRankResponse response = getMyRank();

            assertThat(response.rank()).isNull();
            assertThat(response.participantCount()).isEqualTo(10);
        }
    }

    @Nested
    @DisplayName("운동 시간 내 순위를 조회할 때")
    class GetMyWorkoutDurationRank {

        private MyWorkoutDurationRankResponse getMyRank() {
            return rankingService.getMyWorkoutDurationRank(loginUserId, RankingPeriod.MONTHLY, RankingScope.ALL);
        }

        @Test
        @DisplayName("보드가 없으면 DB 에서 앞선 사람 수에 하나를 더한 값을 순위로 돌려준다")
        void rankIsAheadCountPlusOne() {
            standingMissing(RankingBoard.WORKOUT_DURATION);
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);
            given(workoutDurationRankingQueryDslRepository.countAhead(eq(loginUserId), eq(5400L), any(), any()))
                    .willReturn(3);

            MyWorkoutDurationRankResponse response = getMyRank();

            assertThat(response.rank()).isEqualTo(4);
            assertThat(response.duration()).isEqualTo(5400L);
            assertThat(response.participantCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("기간 안 운동 기록이 없으면 순위가 없다")
        void unrankedWhenNoWorkout() {
            standingMissing(RankingBoard.WORKOUT_DURATION);
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(7);

            MyWorkoutDurationRankResponse response = getMyRank();

            assertThat(response.rank()).isNull();
            assertThat(response.duration()).isZero();
            assertThat(response.participantCount()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("보드를 갱신하거나 다시 만들 때")
    class UpdateAndRebuildBoards {

        @Test
        @DisplayName("기록이 바뀌면 주간·월간 점수를 읽어 보드에 반영하고 볼륨은 소수 둘째 자리를 정수로 변환한다")
        void updatesBothBoardsForAllWindows() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any()))
                    .willReturn(new BigDecimal("1080.50"));
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(3600L);

            rankingService.updateBoards(userId);

            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(108050L));
            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(3600L));
        }

        @Test
        @DisplayName("기간 안 기록이 없으면 점수 없이 보드에 반영한다")
        void savesNullScoreWhenNoWorkout() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any()))
                    .willReturn(null);
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(null);

            rankingService.updateBoards(userId);

            then(redisRankingBoardCache)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(null));
        }

        @Test
        @DisplayName("보드를 다시 만들면 주간·월간 전체 집계를 엔트리로 변환해 보드에 덮어쓴다")
        void rebuildsBothBoardsForAllWindows() {
            given(workoutVolumeRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserVolume(userId, new BigDecimal("1080.50"))));
            given(workoutDurationRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserDuration(userId, 3600)));

            rankingService.rebuildBoards();

            then(redisRankingBoardCache)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(List.of(new RankingEntry(userId, 108050L))));
            then(redisRankingBoardCache)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_DURATION), any(), eq(List.of(new RankingEntry(userId, 3600L))));
        }
    }

    private static <T> Slice<T> sliceOf(List<T> items, boolean hasNext) {
        return new SliceImpl<>(items, PageRequest.of(0, 20), hasNext);
    }
}
