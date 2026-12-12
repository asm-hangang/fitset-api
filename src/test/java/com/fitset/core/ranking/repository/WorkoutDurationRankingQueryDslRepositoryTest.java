package com.fitset.core.ranking.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Slice;

@DisplayName("운동 시간 랭킹 리포지토리")
class WorkoutDurationRankingQueryDslRepositoryTest extends RepositoryTestSupport {

    // KST 2026-06-29(월) 00:00 ~ 2026-07-06(월) 00:00.
    private static final RankingWindow JULY_FIRST_WEEK =
            new RankingWindow(Instant.parse("2026-06-28T15:00:00Z"), Instant.parse("2026-07-05T15:00:00Z"));

    // 동점 정렬을 확인하려면 userId 의 앞뒤가 정해져 있어야 한다.
    private static final UUID EARLIER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID LATER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static final int ONE_WORKOUT_SECONDS = 3600;

    @Autowired
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    private Exercise bench;
    private Exercise pullUp;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
        pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
    }

    private UUID saveWorkout(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), start, start.plusSeconds(3900)))
                .getId();
    }

    private void saveBodyweightWorkout(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(WorkoutFixture.bodyweightWorkoutEntity(userId, pullUp, start, start.plusSeconds(3900)));
    }

    private Slice<UserDuration> findPage(RankingAudience audience, int page, int limit) {
        return workoutDurationRankingQueryDslRepository.findPage(JULY_FIRST_WEEK, audience, PageQuery.of(page, limit));
    }

    @Nested
    @DisplayName("기간 안 운동 시간으로 줄 세울 때")
    class FindPage {

        @Test
        @DisplayName("맨몸 기록도 세고 사용자별로 접어 긴 순으로 준다")
        void includesBodyweightAndOrdersByDurationDesc() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            saveBodyweightWorkout(LATER_ID, "2026-07-02T09:00:00Z");

            assertThat(findPage(RankingAudience.everyone(), 0, 20).getContent())
                    .containsExactly(
                            new UserDuration(LATER_ID, ONE_WORKOUT_SECONDS * 2),
                            new UserDuration(EARLIER_ID, ONE_WORKOUT_SECONDS));
        }

        @Test
        @DisplayName("시간이 같으면 userId 가 앞선 사람이 먼저 온다")
        void earlierUserIdFirstWhenTied() {
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");

            assertThat(findPage(RankingAudience.everyone(), 0, 20).getContent())
                    .extracting(UserDuration::userId)
                    .containsExactly(EARLIER_ID, LATER_ID);
        }

        @Test
        @DisplayName("기간 밖과 지운 기록은 세지 않는다")
        void excludesOutOfWindowAndDeleted() {
            saveWorkout(EARLIER_ID, "2026-07-05T15:00:00Z");
            saveWorkout(EARLIER_ID, "2026-06-28T14:59:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(saveWorkout(LATER_ID, "2026-06-30T09:00:00Z"))
                    .orElseThrow()
                    .deleteBy(LATER_ID, Instant.now());

            assertThat(findPage(RankingAudience.everyone(), 0, 20).getContent()).isEmpty();
        }

        @Test
        @DisplayName("다음 페이지가 남아 있으면 hasNext 가 참이다")
        void hasNextWhenMorePages() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");

            Slice<UserDuration> first = findPage(RankingAudience.everyone(), 0, 1);
            Slice<UserDuration> second = findPage(RankingAudience.everyone(), 1, 1);

            assertThat(first.hasNext()).isTrue();
            assertThat(first.getContent()).extracting(UserDuration::userId).containsExactly(EARLIER_ID);
            assertThat(second.hasNext()).isFalse();
            assertThat(second.getContent()).extracting(UserDuration::userId).containsExactly(LATER_ID);
        }
    }

    @Nested
    @DisplayName("팔로잉 범위로 조회할 때")
    class FindPageWithFollowing {

        @Test
        @DisplayName("고른 사람 밖은 빠진다")
        void excludesOutsideAudience() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            RankingAudience audience = RankingAudience.followingOf(LATER_ID, List.of());

            assertThat(findPage(audience, 0, 20).getContent())
                    .extracting(UserDuration::userId)
                    .containsExactly(LATER_ID);
            assertThat(workoutDurationRankingQueryDslRepository.countParticipants(JULY_FIRST_WEEK, audience))
                    .isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("내 순위를 셀 때")
    class CountForMyRank {

        @Test
        @DisplayName("내 시간은 기간 안 기록을 더한 값이고 없으면 null 이다")
        void myDurationIsSumOrNull() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(EARLIER_ID, "2026-07-02T09:00:00Z");

            assertThat(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(EARLIER_ID, JULY_FIRST_WEEK))
                    .isEqualTo(ONE_WORKOUT_SECONDS * 2L);
            assertThat(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(LATER_ID, JULY_FIRST_WEEK))
                    .isNull();
        }

        @Test
        @DisplayName("더 길거나 같은데 userId 가 앞선 사람을 앞선 사람으로 센다")
        void countsLongerOrTiedWithEarlierUserIdAsAhead() {
            saveWorkout(EARLIER_ID, "2026-06-30T09:00:00Z");
            saveWorkout(LATER_ID, "2026-06-30T09:00:00Z");
            UUID longer = UUID.fromString("00000000-0000-0000-0000-000000000003");
            saveWorkout(longer, "2026-06-30T09:00:00Z");
            saveWorkout(longer, "2026-07-01T09:00:00Z");

            assertThat(workoutDurationRankingQueryDslRepository.countAhead(
                            LATER_ID, ONE_WORKOUT_SECONDS, JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isEqualTo(2);
            assertThat(workoutDurationRankingQueryDslRepository.countAhead(
                            longer, ONE_WORKOUT_SECONDS * 2L, JULY_FIRST_WEEK, RankingAudience.everyone()))
                    .isZero();
        }
    }
}
