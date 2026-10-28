package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Slice;

class WorkoutQueryDslRepositoryTest extends RepositoryTestSupport {

    @Autowired
    WorkoutQueryDslRepository workoutQueryDslRepository;

    private final UUID me = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID 운동(UUID userId, UUID routineId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository.save(WorkoutFixture.benchWorkout(userId, routineId, bench.getId(), start, start.plusSeconds(3900))).getId();
    }

    private Slice<Workout> 목록(WorkoutMonth month, UUID routineId, Instant updatedSince, int limit) {
        return workoutQueryDslRepository.findPage(me, month, routineId, updatedSince, PageQuery.of(0, limit));
    }

    @Nested
    class 조건이_없으면_지우지_않은_내_기록을_최근에_시작한_순으로_준다 {

        @Test
        void 남의_기록과_지운_기록은_빠진다() {
            UUID older = 운동(me, null, "2026-07-03T09:00:00Z");
            UUID newer = 운동(me, null, "2026-07-05T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(운동(me, null, "2026-07-06T09:00:00Z")).delete();
            운동(UUID.randomUUID(), null, "2026-07-07T09:00:00Z");

            assertThat(목록(null, null, null, 20)).extracting(Workout::getId).containsExactly(newer, older);
        }

        @Test
        void 페이지_크기보다_많으면_hasNext_가_참이다() {
            운동(me, null, "2026-07-03T09:00:00Z");
            UUID newer = 운동(me, null, "2026-07-05T09:00:00Z");

            Slice<Workout> page = 목록(null, null, null, 1);

            assertThat(page.getContent()).extracting(Workout::getId).containsExactly(newer);
            assertThat(page.hasNext()).isTrue();
        }
    }

    @Nested
    class 월과_루틴으로_거른다 {

        @Test
        void 월은_KST_로_끊는다() {
            UUID firstMoment = 운동(me, null, "2026-06-30T15:00:00Z");
            운동(me, null, "2026-06-30T14:59:59Z");
            운동(me, null, "2026-07-31T15:00:00Z");

            assertThat(목록(WorkoutMonth.of(YearMonth.of(2026, 7)), null, null, 20))
                    .extracting(Workout::getId)
                    .containsExactly(firstMoment);
        }

        @Test
        void 루틴을_고르면_그_루틴으로_한_기록만_준다() {
            UUID routine = UUID.randomUUID();
            UUID ofRoutine = 운동(me, routine, "2026-07-03T09:00:00Z");
            운동(me, UUID.randomUUID(), "2026-07-04T09:00:00Z");
            운동(me, null, "2026-07-05T09:00:00Z");

            assertThat(목록(null, routine, null, 20)).extracting(Workout::getId).containsExactly(ofRoutine);
        }
    }

    @Nested
    class 동기화는_기준_시각보다_나중에_바뀐_기록을_지운_것까지_오래된_순으로_준다 {

        @Test
        void 기준_시각에_바뀐_기록은_빠지고_지운_기록은_온다() {
            UUID boundary = 운동(me, null, "2026-07-03T09:00:00Z");
            em.flush();
            em.clear();
            Instant since = workoutRepository.findById(boundary).orElseThrow().getUpdatedAt();
            UUID changed = 운동(me, null, "2026-07-01T09:00:00Z");
            UUID deleted = 운동(me, null, "2026-07-02T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(deleted).delete();

            assertThat(목록(null, null, since, 20)).extracting(Workout::getId).containsExactly(changed, deleted);
        }
    }
}
