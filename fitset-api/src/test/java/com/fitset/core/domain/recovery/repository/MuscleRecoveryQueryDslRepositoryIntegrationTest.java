package com.fitset.core.domain.recovery.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.workout.WorkoutPersister;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.RecoveryWindow;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class MuscleRecoveryQueryDslRepositoryIntegrationTest extends ApiIntegrationTestSupport {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");
    private static final RecoveryWindow 최근_여드레 =
            new RecoveryWindow(Instant.parse("2026-09-12T09:00:00Z"), NOW);

    @Autowired
    MuscleRecoveryQueryDslRepository muscleRecoveryQueryDslRepository;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private void 운동을_마친다(UUID userId, String endedAt) {
        Instant end = Instant.parse(endedAt);
        WorkoutPersister.persistBenchWorkoutAt(em, userId, null, bench, end.minusSeconds(3900), end);
    }

    @Nested
    class 구간_안_세트를_운동별로_접는다 {

        @Test
        void 종목의_세트_수를_운동_종료_시각과_함께_돌려준다() {
            운동을_마친다(ownerId, "2026-09-19T10:00:00Z");

            List<ExerciseLoad> loads = muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(ownerId, 최근_여드레);

            assertThat(loads).singleElement()
                    .satisfies(load -> {
                        assertThat(load.exerciseId()).isEqualTo(bench.getId());
                        assertThat(load.endedAt()).isEqualTo(Instant.parse("2026-09-19T10:00:00Z"));
                        assertThat(load.setCount()).isEqualTo(2);
                    });
        }

        @Test
        void 운동이_여럿이면_시각마다_따로_온다() {
            운동을_마친다(ownerId, "2026-09-19T10:00:00Z");
            운동을_마친다(ownerId, "2026-09-17T10:00:00Z");

            List<ExerciseLoad> loads = muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(ownerId, 최근_여드레);

            assertThat(loads).hasSize(2)
                    .extracting(ExerciseLoad::endedAt)
                    .containsExactlyInAnyOrder(
                            Instant.parse("2026-09-19T10:00:00Z"), Instant.parse("2026-09-17T10:00:00Z"));
        }

        @Test
        void 기록이_없으면_빈_목록이다() {
            assertThat(muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(ownerId, 최근_여드레)).isEmpty();
        }
    }

    @Nested
    class 구간_밖_기록은_읽지_않는다 {

        @Test
        void 구간보다_먼저_끝난_운동은_빠진다() {
            운동을_마친다(ownerId, "2026-09-11T10:00:00Z");

            assertThat(muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(ownerId, 최근_여드레)).isEmpty();
        }

        @Test
        void 남의_기록은_섞이지_않는다() {
            운동을_마친다(UUID.randomUUID(), "2026-09-19T10:00:00Z");

            assertThat(muscleRecoveryQueryDslRepository.findExerciseLoadsOwnedBy(ownerId, 최근_여드레)).isEmpty();
        }
    }
}
