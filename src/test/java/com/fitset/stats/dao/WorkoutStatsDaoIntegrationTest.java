package com.fitset.stats.dao;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workout.WorkoutPersister;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WorkoutStatsDaoIntegrationTest extends ApiIntegrationTestSupport {

    private static final StatsPeriod 칠월_첫째주 = new StatsPeriod(LocalDate.parse("2026-07-01"), LocalDate.parse("2026-07-07"));

    @Autowired
    WorkoutStatsDao workoutStatsDao;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private void 운동을_남긴다(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        WorkoutPersister.persistBenchWorkoutAt(em, userId, null, bench, start, start.plusSeconds(3900));
    }

    @Nested
    class 기간_안_운동_기록의_총량을_센다 {

        @Test
        void 운동_횟수와_운동_시간을_더한다() {
            운동을_남긴다(ownerId, "2026-07-03T09:00:00Z");
            운동을_남긴다(ownerId, "2026-07-05T09:00:00Z");

            WorkoutTotal total = workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_첫째주);

            assertThat(total.workoutCount()).isEqualTo(2);
            assertThat(total.workoutDays()).isEqualTo(2);
            assertThat(total.totalActiveDuration()).isEqualTo(7200);
        }

        @Test
        void 하루에_두_번_운동해도_운동_일수는_하루다() {
            운동을_남긴다(ownerId, "2026-07-03T00:00:00Z");
            운동을_남긴다(ownerId, "2026-07-03T09:00:00Z");

            WorkoutTotal total = workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_첫째주);

            assertThat(total.workoutCount()).isEqualTo(2);
            assertThat(total.workoutDays()).isEqualTo(1);
        }

        @Test
        void 운동_일수는_KST_날짜로_센다() {
            운동을_남긴다(ownerId, "2026-07-02T16:00:00Z");
            운동을_남긴다(ownerId, "2026-07-03T09:00:00Z");

            assertThat(workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_첫째주).workoutDays()).isEqualTo(1);
        }

        @Test
        void 기록이_없으면_0_이다() {
            WorkoutTotal total = workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_첫째주);

            assertThat(total.workoutCount()).isZero();
            assertThat(total.workoutDays()).isZero();
            assertThat(total.totalActiveDuration()).isZero();
        }

        @Test
        void 남의_기록은_섞이지_않는다() {
            운동을_남긴다(UUID.randomUUID(), "2026-07-03T09:00:00Z");

            assertThat(workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_첫째주).workoutCount()).isZero();
        }
    }

    @Nested
    class 기간_안_세트를_종목별로_접는다 {

        @Test
        void 세트_수_렙_수_볼륨을_집계한다() {
            운동을_남긴다(ownerId, "2026-07-03T09:00:00Z");
            운동을_남긴다(ownerId, "2026-07-05T09:00:00Z");

            List<ExerciseVolume> volumes = workoutStatsDao.findExerciseVolumesOwnedBy(ownerId, 칠월_첫째주);

            assertThat(volumes).singleElement()
                    .satisfies(volume -> {
                        assertThat(volume.exerciseId()).isEqualTo(bench.getId());
                        assertThat(volume.setCount()).isEqualTo(4);
                        assertThat(volume.reps()).isEqualTo(36);
                        assertThat(volume.volume()).isEqualByComparingTo("2160.00");
                    });
        }

        @Test
        void 기록이_없으면_빈_목록이다() {
            assertThat(workoutStatsDao.findExerciseVolumesOwnedBy(ownerId, 칠월_첫째주)).isEmpty();
        }

        @Test
        void 남의_기록은_섞이지_않는다() {
            운동을_남긴다(UUID.randomUUID(), "2026-07-03T09:00:00Z");

            assertThat(workoutStatsDao.findExerciseVolumesOwnedBy(ownerId, 칠월_첫째주)).isEmpty();
        }
    }

    @Nested
    class 기간의_경계는_KST_로_끊는다 {

        @Test
        void UTC_로_전날_밤이어도_KST_로_그_날이면_센다() {
            운동을_남긴다(ownerId, "2026-07-02T15:00:00Z");

            StatsPeriod 칠월_삼일 = new StatsPeriod(LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-03"));

            assertThat(workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_삼일).workoutCount()).isEqualTo(1);
            assertThat(workoutStatsDao.findExerciseVolumesOwnedBy(ownerId, 칠월_삼일)).hasSize(1);
        }

        @Test
        void KST_로_다음날이면_세지_않는다() {
            운동을_남긴다(ownerId, "2026-07-03T15:00:00Z");

            StatsPeriod 칠월_삼일 = new StatsPeriod(LocalDate.parse("2026-07-03"), LocalDate.parse("2026-07-03"));

            assertThat(workoutStatsDao.findTotalOwnedBy(ownerId, 칠월_삼일).workoutCount()).isZero();
            assertThat(workoutStatsDao.findExerciseVolumesOwnedBy(ownerId, 칠월_삼일)).isEmpty();
        }
    }
}
