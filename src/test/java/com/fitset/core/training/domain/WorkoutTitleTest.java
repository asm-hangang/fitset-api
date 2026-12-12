package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("운동 제목")
class WorkoutTitleTest {
    @Nested
    @DisplayName("제목을 만들 때")
    class Title {

        @ParameterizedTest
        @CsvSource({
            "2026-07-02T18:30:00Z, 금요일 새벽 가슴·삼두 운동",
            "2026-07-03T00:00:00Z, 금요일 아침 가슴·삼두 운동",
            "2026-07-03T03:00:00Z, 금요일 오후 가슴·삼두 운동",
            "2026-07-03T09:00:00Z, 금요일 저녁 가슴·삼두 운동",
            "2026-07-03T13:30:00Z, 금요일 밤 가슴·삼두 운동",
            "2026-07-04T22:00:00Z, 일요일 아침 가슴·삼두 운동",
        })
        @DisplayName("KST 기준 요일과 시간대를 붙인다")
        void attachesKstWeekdayAndTimeOfDay(String startedAt, String expected) {
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(UUID.randomUUID()),
                    MuscleCategoryFixture.tricepsEntity(UUID.randomUUID()));
            assertThat(WorkoutTitle.of(Instant.parse(startedAt), muscles)).isEqualTo(expected);
        }

        @Test
        @DisplayName("주동 근육이 없으면 근육 없이 만든다")
        void omitsMuscleWhenNoPrimary() {
            assertThat(WorkoutTitle.of(Instant.parse("2026-07-03T09:00:00Z"), List.of()))
                    .isEqualTo("금요일 저녁 운동");
        }
    }
}
