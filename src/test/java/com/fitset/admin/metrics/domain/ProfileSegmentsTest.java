package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("프로필 분포")
class ProfileSegmentsTest {

    private final ProfileSegments segments = new ProfileSegments(List.of(
            new ProfileSegment(Gender.MALE, Level.BEGINNER, WorkoutGoal.HYPERTROPHY, 1998, 3),
            new ProfileSegment(Gender.MALE, Level.ADVANCED, WorkoutGoal.STRENGTH, 2005, 2),
            new ProfileSegment(Gender.FEMALE, Level.BEGINNER, WorkoutGoal.HYPERTROPHY, 1990, 4)));

    @Nested
    @DisplayName("속성별로 셀 때")
    class CountBy {

        @Test
        @DisplayName("값마다 사용자를 더하고 없는 값은 0 으로 채운다")
        void sumsPerValueAndFillsZero() {
            assertThat(segments.countBy(Level.class, ProfileSegment::level))
                    .containsExactly(
                            entry(Level.BEGINNER, 7L), entry(Level.INTERMEDIATE, 0L), entry(Level.ADVANCED, 2L));
            assertThat(segments.userCount()).isEqualTo(9);
        }
    }

    @Nested
    @DisplayName("연령대별로 셀 때")
    class CountByAgeGroup {

        @Test
        @DisplayName("올해에서 태어난 해를 뺀 나이를 10살 단위로 묶어 어린 순으로 센다")
        void groupsAgesByDecade() {
            assertThat(segments.countByAgeGroup(LocalDate.parse("2026-11-10")))
                    .containsExactly(entry(20, 5L), entry(30, 4L));
        }
    }
}
