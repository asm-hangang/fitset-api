package com.fitset.core.ranking.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Slice;

@DisplayName("운동 볼륨 랭킹 리포지토리")
class WorkoutVolumeRankingQueryDslRepositoryTest extends RepositoryTestSupport {

    // KST 2026-06-29(월) 00:00 ~ 2026-07-06(월) 00:00.
    private static final RankingWindow JULY_FIRST_WEEK =
            new RankingWindow(Instant.parse("2026-06-28T15:00:00Z"), Instant.parse("2026-07-05T15:00:00Z"));

    // 동점 정렬을 확인하려면 userId 의 앞뒤가 정해져 있어야 한다.
    private static final UUID EARLIER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID LATER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static final BigDecimal ONE_WORKOUT_VOLUME = new BigDecimal("1080.00");

    @Autowired
    WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;

    private Exercise bench;
    private Exercise pullUp;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
        pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
    }

    private void saveWorkout(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), start, start.plusSeconds(3900)));
    }

    private void saveBodyweightWorkout(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(WorkoutFixture.bodyweightWorkoutEntity(userId, pullUp, start, start.plusSeconds(3900)));
    }

    private Slice<UserVolume> findPage(int page, int limit) {
        return workoutVolumeRankingQueryDslRepository.findPage(
                JULY_FIRST_WEEK, RankingAudience.everyone(), PageQuery.of(page, limit));
    }

    @Nested
    @DisplayName("기간 안 볼륨으로 줄 세울 때")
    class FindPage {

        @Test
        @DisplayName("사용자별로 접어 볼륨 내림차순으로 준다")
        void foldsByUserOrderByVolumeDesc() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-07-02T09:00:00Z");

            Slice<UserVolume> page = findPage(0, 20);

            assertThat(page.getContent()).extracting(UserVolume::userId).containsExactly(LATER_ID, EARLIER_ID);
            assertThat(page.getContent().getFirst().volume()).isEqualByComparingTo("2160.00");
            assertThat(page.getContent().getLast().volume()).isEqualByComparingTo(ONE_WORKOUT_VOLUME);
        }

        @Test
        @DisplayName("볼륨이 같으면 userId 가 앞선 사람이 먼저 온다")
        void earlierUserIdFirstWhenTied() {
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");

            assertThat(findPage(0, 20).getContent())
                    .extracting(UserVolume::userId)
                    .containsExactly(EARLIER_ID, LATER_ID);
        }

        @Test
        @DisplayName("기록이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoWorkout() {
            assertThat(findPage(0, 20).getContent()).isEmpty();
        }

        @Test
        @DisplayName("맨몸 기록만 있으면 줄에 서지 않는다")
        void excludesBodyweightOnly() {
            saveBodyweightWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");

            assertThat(findPage(0, 20).getContent()).isEmpty();
        }
    }

    @Nested
    @DisplayName("기간 경계를 따질 때")
    class WindowBoundary {

        @Test
        @DisplayName("UTC 로 일요일 밤이어도 KST 로 월요일이면 센다")
        void countsWhenKstMondayThoughUtcSunday() {
            saveWorkout(EARLIER_ID, "2026-06-28T15:30:00Z");

            assertThat(findPage(0, 20).getContent()).hasSize(1);
        }

        @Test
        @DisplayName("KST 로 다음 주 월요일이면 세지 않는다")
        void excludesKstNextMonday() {
            saveWorkout(EARLIER_ID, "2026-07-05T15:00:00Z");

            assertThat(findPage(0, 20).getContent()).isEmpty();
        }
    }

    @Nested
    @DisplayName("페이지를 나눌 때")
    class Paging {

        @Test
        @DisplayName("다음 페이지가 남아 있으면 hasNext 가 참이다")
        void hasNextWhenMorePages() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");

            Slice<UserVolume> first = findPage(0, 1);
            Slice<UserVolume> second = findPage(1, 1);

            assertThat(first.hasNext()).isTrue();
            assertThat(first.getContent()).extracting(UserVolume::userId).containsExactly(EARLIER_ID);
            assertThat(second.hasNext()).isFalse();
            assertThat(second.getContent()).extracting(UserVolume::userId).containsExactly(LATER_ID);
        }
    }

    @Nested
    @DisplayName("내 순위를 셀 때")
    class CountForMyRank {

        @Test
        @DisplayName("내 볼륨은 기간 안 기록을 접은 값이다")
        void myVolumeIsSumInWindow() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-07-02T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(EARLIER_ID, JULY_FIRST_WEEK))
                    .isEqualByComparingTo("2160.00");
        }

        @Test
        @DisplayName("기간 안 중량 기록이 없으면 null 이다")
        void nullWhenNoWeightedWorkout() {
            saveBodyweightWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(EARLIER_ID, JULY_FIRST_WEEK))
                    .isNull();
        }

        @Test
        @DisplayName("참가자는 기간 안 중량 기록을 남긴 사람 수다")
        void participantsAreUsersWithWeightedWorkout() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-07-02T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            saveBodyweightWorkout(UUID.randomUUID(), "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countParticipants(
                            JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isEqualTo(2);
        }

        @Test
        @DisplayName("볼륨이 더 큰 사람을 앞선 사람으로 센다")
        void countsHigherVolumeAsAhead() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-07-02T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(
                            LATER_ID, ONE_WORKOUT_VOLUME, JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isEqualTo(1);
            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(
                            EARLIER_ID, new BigDecimal("2160.00"), JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isZero();
        }

        @Test
        @DisplayName("동점이면 userId 가 앞선 사람만 앞선 사람으로 센다")
        void countsOnlyEarlierUserIdAsAheadWhenTied() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");

            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(
                            LATER_ID, ONE_WORKOUT_VOLUME, JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isEqualTo(1);
            assertThat(workoutVolumeRankingQueryDslRepository.countAhead(
                            EARLIER_ID, ONE_WORKOUT_VOLUME, JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isZero();
        }
    }

    @Nested
    @DisplayName("팔로잉 범위로 조회할 때")
    class FindPageWithFollowing {

        @Test
        @DisplayName("고른 사람 밖과 지운 기록은 빠진다")
        void excludesOutsideAudienceAndDeleted() {
            UUID followee = UUID.randomUUID();
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(followee, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(workoutRepository
                            .save(WorkoutFixture.benchWorkoutEntity(
                                    followee,
                                    null,
                                    bench.getId(),
                                    Instant.parse("2026-07-01T09:00:00Z"),
                                    Instant.parse("2026-07-01T10:05:00Z")))
                            .getId())
                    .orElseThrow()
                    .deleteBy(followee, Instant.now());
            RankingAudience audience = RankingAudience.followingOf(EARLIER_ID, List.of(followee));

            assertThat(workoutVolumeRankingQueryDslRepository
                            .findPage(JULY_FIRST_WEEK, audience, PageQuery.of(0, 20))
                            .getContent())
                    .extracting(UserVolume::userId)
                    .containsExactly(EARLIER_ID, followee);
            assertThat(workoutVolumeRankingQueryDslRepository.countParticipants(JULY_FIRST_WEEK, audience))
                    .isEqualTo(2);
        }
    }
}
