package com.fitset.workout.component;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.common.page.PageQuery;
import com.fitset.common.page.PageSlice;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ExerciseSetHistoryFinderIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    ExerciseSetHistoryFinder exerciseSetHistoryFinder;

    @Autowired
    WorkoutManager workoutManager;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private NewWorkoutSet 세트(int reps) {
        return new NewWorkoutSet(new BigDecimal("60.00"), reps, 0, 60);
    }

    private NewWorkoutExercise 벤치(NewWorkoutSet... sets) {
        return new NewWorkoutExercise(bench.id(), List.of(sets));
    }

    private void 운동을_남긴다(UUID userId, Instant startedAt, NewWorkoutExercise... exercises) {
        workoutManager.save(new NewWorkout(userId, null, startedAt,
                startedAt.plusSeconds(3600), WorkoutFixture.ACTIVE_DURATION_SECONDS, List.of(exercises)));
        em.flush();
        em.clear();
    }

    private PageSlice<ExerciseSetHistory> 기록(int page, int limit) {
        return exerciseSetHistoryFinder.findPageOwnedBy(ownerId, bench.id(), PageQuery.of(page, limit));
    }

    @Nested
    class 사용자는_한_종목의_세트_기록을_페이지로_받는다 {

        @Test
        void 세트에_기록_시각과_수행_정보가_담긴다() {
            // given
            운동을_남긴다(ownerId, WorkoutFixture.STARTED_AT, 벤치(세트(10)));

            // when
            PageSlice<ExerciseSetHistory> page = 기록(0, 20);

            // then
            assertThat(page.items()).singleElement()
                    .extracting(ExerciseSetHistory::orderIndex, ExerciseSetHistory::weight,
                            ExerciseSetHistory::reps, ExerciseSetHistory::rest)
                    .containsExactly(0, new BigDecimal("60.00"), 10, 60);
            assertThat(page.items().getFirst().createdAt()).isNotNull();
        }

        // 기록 시각 내림차순이라 가장 마지막에 남긴 세트가 맨 앞에 선다.
        @Test
        void 나중에_남긴_세트가_앞에_온다() {
            // given
            운동을_남긴다(ownerId, WorkoutFixture.STARTED_AT, 벤치(세트(10), 세트(8)));
            운동을_남긴다(ownerId, WorkoutFixture.STARTED_AT.plusSeconds(86400), 벤치(세트(12)));

            // when & then
            assertThat(기록(0, 20).items())
                    .extracting(ExerciseSetHistory::reps).containsExactly(12, 8, 10);
        }

        @Test
        void 다른_종목_세트는_빠진다() {
            // given
            Exercise squat = ExercisePersister.persistSquat(em, bench.equipmentId());
            운동을_남긴다(ownerId, WorkoutFixture.STARTED_AT,
                    new NewWorkoutExercise(squat.id(), List.of(세트(10))));

            // when & then
            assertThat(기록(0, 20).items()).isEmpty();
        }

        @Test
        void 남의_세트는_보이지_않는다() {
            // given
            운동을_남긴다(UUID.randomUUID(), WorkoutFixture.STARTED_AT, 벤치(세트(10)));

            // when & then
            assertThat(기록(0, 20).items()).isEmpty();
        }

        @Test
        void limit_만큼_끊고_다음_페이지가_있는지_알려준다() {
            // given
            운동을_남긴다(ownerId, WorkoutFixture.STARTED_AT, 벤치(세트(10), 세트(8)));

            // when
            PageSlice<ExerciseSetHistory> first = 기록(0, 1);
            PageSlice<ExerciseSetHistory> second = 기록(1, 1);

            // then
            assertThat(first.items()).extracting(ExerciseSetHistory::reps).containsExactly(8);
            assertThat(first.hasNext()).isTrue();
            assertThat(second.items()).extracting(ExerciseSetHistory::reps).containsExactly(10);
            assertThat(second.hasNext()).isFalse();
        }
    }
}
