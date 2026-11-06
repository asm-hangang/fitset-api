package com.fitset.admin.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.admin.domain.DailySignup;
import com.fitset.admin.domain.DailyWorkout;
import com.fitset.domain.RepositoryTestSupport;
import com.fitset.domain.exercise.Exercise;
import com.fitset.fixture.training.workout.WorkoutFixture;
import com.fitset.fixture.user.UserFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("관리자 통계 리포지토리")
class AdminStatsRepositoryTest extends RepositoryTestSupport {

    @Autowired AdminStatsRepository adminStatsRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID workoutOf(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), start, start.plusSeconds(3900))).getId();
    }

    @Nested
    @DisplayName("일별 가입자를 셀 때")
    class FindDailySignupsSince {

        @Test
        @DisplayName("기준 시각 이후 가입자만 KST 오늘 날짜로 센다")
        void countsSignupsSinceAsToday() {
            Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
            userRepository.save(UserFixture.userEntity("a@fitset.app"));
            userRepository.save(UserFixture.userEntity("b@fitset.app"));

            assertThat(adminStatsRepository.findDailySignupsSince(since))
                    .singleElement()
                    .isEqualTo(new DailySignup(LocalDate.now(ZoneId.of("Asia/Seoul")), 2));
            assertThat(adminStatsRepository.findDailySignupsSince(Instant.now().plus(1, ChronoUnit.HOURS))).isEmpty();
        }
    }

    @Nested
    @DisplayName("일별 운동을 셀 때")
    class FindDailyWorkoutsSince {

        @Test
        @DisplayName("지운 기록과 기준 시각 전 기록은 빠진다")
        void excludesDeletedAndBeforeSince() {
            workoutOf(me, "2026-07-02T16:00:00Z");
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(other, "2026-07-03T14:59:00Z");
            workoutOf(other, "2026-07-03T15:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(workoutOf(other, "2026-07-03T10:00:00Z")).delete();
            workoutOf(me, "2026-06-30T09:00:00Z");

            assertThat(adminStatsRepository.findDailyWorkoutsSince(Instant.parse("2026-07-01T00:00:00Z")))
                    .containsExactlyInAnyOrder(
                            new DailyWorkout(LocalDate.parse("2026-07-03"), 3, 2),
                            new DailyWorkout(LocalDate.parse("2026-07-04"), 1, 1));
        }
    }
}
