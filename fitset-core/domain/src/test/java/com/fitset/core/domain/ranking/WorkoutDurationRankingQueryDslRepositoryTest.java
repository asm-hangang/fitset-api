package com.fitset.core.domain.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WorkoutDurationRankingQueryDslRepositoryTest extends RepositoryTestSupport {

    // KST 2026-06-29(월) 00:00 ~ 2026-07-06(월) 00:00.
    private static final RankingWindow 칠월_첫째주 =
            new RankingWindow(Instant.parse("2026-06-28T15:00:00Z"), Instant.parse("2026-07-05T15:00:00Z"));

    // 동점 정렬을 확인하려면 userId 의 앞뒤가 정해져 있어야 한다.
    private static final UUID 앞선_아이디 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID 뒤선_아이디 = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static final int 한_번의_시간 = 3600;

    @Autowired
    WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    private Exercise bench;
    private Exercise pullUp;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
        pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
    }

    private UUID 운동을_남긴다(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository.save(WorkoutFixture.benchWorkout(userId, bench.getId(), start, start.plusSeconds(3900))).getId();
    }

    private void 맨몸_운동을_남긴다(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        workoutRepository.save(WorkoutFixture.bodyweightWorkout(userId, pullUp, start, start.plusSeconds(3900)));
    }

    private PaginationResponse<UserDuration> 랭킹을_읽는다(RankingAudience audience, int page, int limit) {
        return workoutDurationRankingQueryDslRepository.findPage(칠월_첫째주, audience, PageQuery.of(page, limit));
    }

    @Nested
    class 기간_안_운동_시간으로_줄_세운다 {

        @Test
        void 맨몸_기록도_세고_사용자별로_접어_긴_순으로_준다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            맨몸_운동을_남긴다(뒤선_아이디, "2026-07-02T09:00:00Z");

            assertThat(랭킹을_읽는다(RankingAudience.everyone(), 0, 20).items())
                    .containsExactly(new UserDuration(뒤선_아이디, 한_번의_시간 * 2), new UserDuration(앞선_아이디, 한_번의_시간));
        }

        @Test
        void 시간이_같으면_userId_가_앞선_사람이_먼저_온다() {
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");

            assertThat(랭킹을_읽는다(RankingAudience.everyone(), 0, 20).items())
                    .extracting(UserDuration::userId)
                    .containsExactly(앞선_아이디, 뒤선_아이디);
        }

        @Test
        void 기간_밖과_지운_기록은_세지_않는다() {
            운동을_남긴다(앞선_아이디, "2026-07-05T15:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-06-28T14:59:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z")).delete();

            assertThat(랭킹을_읽는다(RankingAudience.everyone(), 0, 20).items()).isEmpty();
        }

        @Test
        void 다음_페이지가_남아_있으면_hasNext_가_참이다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");

            PaginationResponse<UserDuration> first = 랭킹을_읽는다(RankingAudience.everyone(), 0, 1);
            PaginationResponse<UserDuration> second = 랭킹을_읽는다(RankingAudience.everyone(), 1, 1);

            assertThat(first.hasNext()).isTrue();
            assertThat(first.items()).extracting(UserDuration::userId).containsExactly(앞선_아이디);
            assertThat(second.hasNext()).isFalse();
            assertThat(second.items()).extracting(UserDuration::userId).containsExactly(뒤선_아이디);
        }
    }

    @Nested
    class 팔로잉_랭킹은_나와_팔로잉만_센다 {

        @Test
        void 고른_사람_밖은_빠진다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            RankingAudience audience = RankingAudience.followingOf(뒤선_아이디, List.of());

            assertThat(랭킹을_읽는다(audience, 0, 20).items()).extracting(UserDuration::userId).containsExactly(뒤선_아이디);
            assertThat(workoutDurationRankingQueryDslRepository.countParticipants(칠월_첫째주, audience)).isEqualTo(1);
        }
    }

    @Nested
    class 내_순위를_세기_위해_내_시간과_앞선_사람을_센다 {

        @Test
        void 내_시간은_기간_안_기록을_더한_값이고_없으면_null_이다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(앞선_아이디, "2026-07-02T09:00:00Z");

            assertThat(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(앞선_아이디, 칠월_첫째주))
                    .isEqualTo(한_번의_시간 * 2L);
            assertThat(workoutDurationRankingQueryDslRepository.findDurationOwnedBy(뒤선_아이디, 칠월_첫째주)).isNull();
        }

        @Test
        void 더_길거나_같은데_userId_가_앞선_사람을_앞선_사람으로_센다() {
            운동을_남긴다(앞선_아이디, "2026-06-30T09:00:00Z");
            운동을_남긴다(뒤선_아이디, "2026-06-30T09:00:00Z");
            UUID longer = UUID.fromString("00000000-0000-0000-0000-000000000003");
            운동을_남긴다(longer, "2026-06-30T09:00:00Z");
            운동을_남긴다(longer, "2026-07-01T09:00:00Z");

            assertThat(workoutDurationRankingQueryDslRepository.countAhead(뒤선_아이디, 한_번의_시간, 칠월_첫째주, RankingAudience.everyone()))
                    .isEqualTo(2);
            assertThat(workoutDurationRankingQueryDslRepository.countAhead(longer, 한_번의_시간 * 2L, 칠월_첫째주, RankingAudience.everyone()))
                    .isZero();
        }
    }
}
