package com.fitset.core.ranking.service;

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
import com.fitset.core.ranking.repository.RankingBoardRedisRepository;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.repository.UserProfileRepository;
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
@DisplayName("랭킹 서비스")
class RankingServiceTest {

    @Mock
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    @Mock
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    FollowRepository followRepository;

    @Mock
    RankingBoardRedisRepository rankingBoardRedisRepository;

    @InjectMocks
    RankingService rankingService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("볼륨 랭킹을 조회할 때")
    class GetWorkoutVolumeRanking {

        private WorkoutVolumeRankingResponse getRanking(int page, int limit) {
            return rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(page, limit));
        }

        @Test
        @DisplayName("조회된 차례대로 순번과 프로필이 붙는다")
        void attachesRankAndProfileInOrder() {
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(
                            List.of(
                                    new UserVolume(loginUserId, new BigDecimal("2160.00")),
                                    new UserVolume(otherUserId, new BigDecimal("1080.00"))),
                            true));
            given(userProfileRepository.findAllByUserIdIn(any()))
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
        @DisplayName("다음 페이지는 앞 페이지 다음 번호로 이어진다")
        void continuesRankOnNextPage() {
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(new UserVolume(loginUserId, new BigDecimal("500.00"))), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutVolumeRankingResponse page = getRanking(2, 20);

            assertThat(page.items())
                    .extracting(WorkoutVolumeRankingResponse.UserResponse::rank)
                    .containsExactly(41);
        }

        @Test
        @DisplayName("볼륨이 같아도 순위를 묶지 않는다")
        void noTiesWhenSameVolume() {
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(
                            List.of(
                                    new UserVolume(loginUserId, new BigDecimal("1080.00")),
                                    new UserVolume(otherUserId, new BigDecimal("1080.00"))),
                            false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(
                            UserProfileFixture.profile(loginUserId, "일등"),
                            UserProfileFixture.profile(otherUserId, "이등")));

            assertThat(getRanking(0, 20).items())
                    .extracting(WorkoutVolumeRankingResponse.UserResponse::rank)
                    .containsExactly(1, 2);
        }

        @Test
        @DisplayName("조회된 것이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNone() {
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(), false));
            given(userProfileRepository.findAllByUserIdIn(any())).willReturn(List.of());

            assertThat(getRanking(0, 20).items()).isEmpty();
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
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(new BigDecimal("1080.00"));
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);
            given(workoutVolumeRankingQueryDslRepository.countAhead(eq(loginUserId), any(), any(), any()))
                    .willReturn(3);

            MyWorkoutVolumeRankResponse rank = getMyRank();

            assertThat(rank.rank()).isEqualTo(4);
            assertThat(rank.volume()).isEqualByComparingTo("1080.00");
            assertThat(rank.participantCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("기간 안 중량 기록이 없으면 순위가 없다")
        void noRankWhenNoWeightedWorkout() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(loginUserId), any()))
                    .willReturn(null);
            given(workoutVolumeRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);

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
            return rankingService.getWorkoutDurationRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(page, limit));
        }

        @Test
        @DisplayName("조회된 차례대로 순번과 프로필이 붙는다")
        void attachesRankAndProfileInOrder() {
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(
                            List.of(new UserDuration(loginUserId, 5400), new UserDuration(otherUserId, 3600)), true));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(
                            UserProfileFixture.profile(loginUserId, "일등"),
                            UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutDurationRankingResponse page = getRanking(0, 20);

            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::rank)
                    .containsExactly(1, 2);
            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::nickname)
                    .containsExactly("일등", "이등");
            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::duration)
                    .containsExactly(5400, 3600);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("다음 페이지는 앞 페이지 다음 번호로 이어진다")
        void continuesRankOnNextPage() {
            given(workoutDurationRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(new UserDuration(loginUserId, 1800)), false));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId)));

            WorkoutDurationRankingResponse page = getRanking(2, 20);

            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::rank)
                    .containsExactly(41);
            assertThat(page.hasNext()).isFalse();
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
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(5400L);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);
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
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(loginUserId), any()))
                    .willReturn(null);
            given(workoutDurationRankingQueryDslRepository.countParticipants(any(), any()))
                    .willReturn(10);

            MyWorkoutDurationRankResponse rank = getMyRank();

            assertThat(rank.rank()).isNull();
            assertThat(rank.duration()).isZero();
            assertThat(rank.participantCount()).isEqualTo(10);
        }
    }

    @Nested
    @DisplayName("랭킹 보드가 있을 때")
    class WithBoard {

        @Test
        @DisplayName("볼륨 랭킹은 보드의 한 쪽을 읽어 다음 번호로 순번을 붙이고 DB 집계를 쓰지 않는다")
        void readsVolumePageFromBoard() {
            given(rankingBoardRedisRepository.findPage(eq(RankingBoard.WORKOUT_VOLUME), any(), any(), any()))
                    .willReturn(Optional.of(sliceOf(List.of(new RankingEntry(otherUserId, 108000L)), false)));
            given(userProfileRepository.findAllByUserIdIn(List.of(otherUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(otherUserId, "이등")));

            WorkoutVolumeRankingResponse page = rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(1, 20));

            assertThat(page.items())
                    .extracting(
                            WorkoutVolumeRankingResponse.UserResponse::rank,
                            WorkoutVolumeRankingResponse.UserResponse::volume)
                    .containsExactly(tuple(21, new BigDecimal("1080.00")));
            then(workoutVolumeRankingQueryDslRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("프로필이 먼저 지워진 사용자는 목록에서 뺀다")
        void skipsUserWithoutProfile() {
            given(rankingBoardRedisRepository.findPage(eq(RankingBoard.WORKOUT_DURATION), any(), any(), any()))
                    .willReturn(Optional.of(sliceOf(
                            List.of(new RankingEntry(otherUserId, 7200L), new RankingEntry(loginUserId, 3600L)),
                            false)));
            given(userProfileRepository.findAllByUserIdIn(any()))
                    .willReturn(List.of(UserProfileFixture.profile(loginUserId, "본인")));

            WorkoutDurationRankingResponse page = rankingService.getWorkoutDurationRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));

            assertThat(page.items())
                    .extracting(WorkoutDurationRankingResponse.UserResponse::userId)
                    .containsExactly(loginUserId);
        }

        @Test
        @DisplayName("내 볼륨 순위는 보드의 순번·점수·인원수로 주고 DB 집계를 쓰지 않는다")
        void readsMyVolumeRankFromBoard() {
            given(rankingBoardRedisRepository.findStanding(
                            eq(RankingBoard.WORKOUT_VOLUME), any(), any(), eq(loginUserId)))
                    .willReturn(Optional.of(RankingStanding.ranked(250050L, 5, 30)));

            MyWorkoutVolumeRankResponse response =
                    rankingService.getMyWorkoutVolumeRank(loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL);

            assertThat(response.rank()).isEqualTo(5);
            assertThat(response.volume()).isEqualByComparingTo("2500.50");
            assertThat(response.participantCount()).isEqualTo(30);
            then(workoutVolumeRankingQueryDslRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("보드에 내가 없으면 순위 없이 참여 인원만 준다")
        void unrankedWhenAbsentFromBoard() {
            given(rankingBoardRedisRepository.findStanding(
                            eq(RankingBoard.WORKOUT_DURATION), any(), any(), eq(loginUserId)))
                    .willReturn(Optional.of(RankingStanding.unranked(7)));

            MyWorkoutDurationRankResponse response =
                    rankingService.getMyWorkoutDurationRank(loginUserId, RankingPeriod.MONTHLY, RankingScope.ALL);

            assertThat(response.rank()).isNull();
            assertThat(response.duration()).isZero();
            assertThat(response.participantCount()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("랭킹 대상을 정할 때")
    class Audience {

        @Test
        @DisplayName("전체 범위면 팔로잉을 읽지 않고 모두를 대상으로 한다")
        void everyoneWhenAll() {
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(), false));

            rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.ALL, PageQuery.of(0, 20));

            then(followRepository).shouldHaveNoInteractions();
            then(workoutVolumeRankingQueryDslRepository)
                    .should()
                    .findPage(any(), eq(RankingAudience.everyone()), any());
        }

        @Test
        @DisplayName("팔로잉 범위면 나와 내가 팔로우한 사용자만 대상으로 한다")
        void meAndFolloweesWhenFollowing() {
            given(followRepository.findFolloweeIdsByFollowerId(loginUserId)).willReturn(List.of(otherUserId));
            given(workoutVolumeRankingQueryDslRepository.findPage(any(), any(), any()))
                    .willReturn(sliceOf(List.of(), false));

            rankingService.getWorkoutVolumeRanking(
                    loginUserId, RankingPeriod.WEEKLY, RankingScope.FOLLOWING, PageQuery.of(0, 20));

            then(workoutVolumeRankingQueryDslRepository)
                    .should()
                    .findPage(any(), eq(RankingAudience.followingOf(loginUserId, List.of(otherUserId))), any());
        }
    }

    @Nested
    @DisplayName("기록이 바뀌었을 때")
    class UpdateBoards {

        @Test
        @DisplayName("그 사용자의 주간·월간 볼륨과 운동 시간 합계를 다시 읽어 보드에 반영한다")
        void savesRecomputedTotals() {
            given(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(eq(userId), any()))
                    .willReturn(new BigDecimal("1080.50"));
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(3600L);

            rankingService.updateBoards(userId);

            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(108050L));
            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(3600L));
        }

        @Test
        @DisplayName("남은 기록이 없으면 보드에서 뺀다")
        void removesWhenNoWorkoutLeft() {
            given(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(eq(userId), any()))
                    .willReturn(null);

            rankingService.updateBoards(userId);

            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(userId), eq(null));
            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .save(eq(RankingBoard.WORKOUT_DURATION), any(), eq(userId), eq(null));
        }
    }

    @Nested
    @DisplayName("보드를 다시 만들 때")
    class RebuildBoards {

        @Test
        @DisplayName("주간·월간 볼륨과 운동 시간 합계를 DB 에서 모아 통째로 바꾼다")
        void replacesBoardsOfCurrentWindows() {
            given(workoutVolumeRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserVolume(userId, new BigDecimal("1080.50"))));
            given(workoutDurationRankingQueryDslRepository.findAll(any()))
                    .willReturn(List.of(new UserDuration(userId, 3600)));

            rankingService.rebuildBoards();

            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_VOLUME), any(), eq(List.of(new RankingEntry(userId, 108050L))));
            then(rankingBoardRedisRepository)
                    .should(times(2))
                    .replaceAll(eq(RankingBoard.WORKOUT_DURATION), any(), eq(List.of(new RankingEntry(userId, 3600L))));
        }
    }

    private static <T> Slice<T> sliceOf(List<T> items, boolean hasNext) {
        return new SliceImpl<>(items, PageRequest.of(0, 20), hasNext);
    }
}
