package com.fitset.core.training.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutMonth;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Slice;

@DisplayName("운동 기록 QueryDSL 리포지토리")
class WorkoutQueryDslRepositoryTest extends RepositoryTestSupport {

    @Autowired
    WorkoutQueryDslRepository workoutQueryDslRepository;

    private final UUID me = UUID.randomUUID();
    private Exercise bench;

    @Test
    @DisplayName("운동 20개를 읽을 때 심박 요약을 건별로 조회하지 않는다")
    void loadsPageWithoutExtraHeartRateQueries() {
        for (int i = 0; i < 20; i++) workoutOf(me, null, "2026-07-03T09:00:00Z");
        em.flush();
        em.clear();
        var stats = em.getEntityManagerFactory()
                .unwrap(org.hibernate.SessionFactory.class)
                .getStatistics();
        boolean previous = stats.isStatisticsEnabled();
        try {
            stats.setStatisticsEnabled(true);
            long before = stats.getPrepareStatementCount();
            assertThat(findPage(null, null, null, 20).getContent()).hasSize(20);
            assertThat(stats.getPrepareStatementCount() - before).isEqualTo(1);
        } finally {
            stats.setStatisticsEnabled(previous);
        }
    }

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID workoutOf(UUID userId, UUID routineId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(
                        userId, routineId, bench.getId(), start, start.plusSeconds(3900)))
                .getId();
    }

    private Slice<Workout> findPage(WorkoutMonth month, UUID routineId, Instant updatedSince, int limit) {
        return workoutQueryDslRepository.findPage(me, month, routineId, updatedSince, PageQuery.of(0, limit));
    }

    @Nested
    @DisplayName("조건 없이 조회할 때")
    class FindPageWithoutFilter {

        @Test
        @DisplayName("남의 기록과 지운 기록은 빠진다")
        void excludesOthersAndDeleted() {
            UUID older = workoutOf(me, null, "2026-07-03T09:00:00Z");
            UUID newer = workoutOf(me, null, "2026-07-05T09:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(workoutOf(me, null, "2026-07-06T09:00:00Z"))
                    .orElseThrow()
                    .delete();
            workoutOf(UUID.randomUUID(), null, "2026-07-07T09:00:00Z");

            assertThat(findPage(null, null, null, 20))
                    .extracting(Workout::getId)
                    .containsExactly(newer, older);
        }

        @Test
        @DisplayName("페이지 크기보다 많으면 hasNext 가 참이다")
        void hasNextWhenMoreThanPageSize() {
            workoutOf(me, null, "2026-07-03T09:00:00Z");
            UUID newer = workoutOf(me, null, "2026-07-05T09:00:00Z");

            Slice<Workout> page = findPage(null, null, null, 1);

            assertThat(page.getContent()).extracting(Workout::getId).containsExactly(newer);
            assertThat(page.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("월과 루틴으로 거를 때")
    class FilterByMonthAndRoutine {

        @Test
        @DisplayName("월은 KST 로 끊는다")
        void cutsMonthByKst() {
            UUID firstMoment = workoutOf(me, null, "2026-06-30T15:00:00Z");
            workoutOf(me, null, "2026-06-30T14:59:59Z");
            workoutOf(me, null, "2026-07-31T15:00:00Z");

            assertThat(findPage(WorkoutMonth.of(YearMonth.of(2026, 7)), null, null, 20))
                    .extracting(Workout::getId)
                    .containsExactly(firstMoment);
        }

        @Test
        @DisplayName("루틴을 고르면 그 루틴으로 한 기록만 준다")
        void returnsOnlySelectedRoutine() {
            UUID routine = UUID.randomUUID();
            UUID ofRoutine = workoutOf(me, routine, "2026-07-03T09:00:00Z");
            workoutOf(me, UUID.randomUUID(), "2026-07-04T09:00:00Z");
            workoutOf(me, null, "2026-07-05T09:00:00Z");

            assertThat(findPage(null, routine, null, 20))
                    .extracting(Workout::getId)
                    .containsExactly(ofRoutine);
        }
    }

    @Nested
    @DisplayName("기준 시각 이후 바뀐 기록을 조회할 때")
    class FindPageUpdatedSince {

        @Test
        @DisplayName("기준 시각에 바뀐 기록은 빠지고 지운 기록은 온다")
        void excludesBoundaryAndIncludesDeleted() {
            UUID boundary = workoutOf(me, null, "2026-07-03T09:00:00Z");
            em.flush();
            em.clear();
            Instant since = workoutRepository.findById(boundary).orElseThrow().getUpdatedAt();
            UUID changed = workoutOf(me, null, "2026-07-01T09:00:00Z");
            UUID deleted = workoutOf(me, null, "2026-07-02T09:00:00Z");
            workoutRepository.findByIdAndDeletedAtIsNull(deleted).orElseThrow().delete();

            assertThat(findPage(null, null, since, 20))
                    .extracting(Workout::getId)
                    .containsExactly(changed, deleted);
        }
    }
}
