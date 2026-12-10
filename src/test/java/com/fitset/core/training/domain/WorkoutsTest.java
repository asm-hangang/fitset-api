package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.social.FeedFixture;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 기록 목록")
class WorkoutsTest {

    @Nested
    @DisplayName("종목을 모을 때")
    class ExerciseIds {

        @Test
        @DisplayName("여러 기록의 종목을 겹치지 않게 모은다")
        void collectsDistinctExerciseIds() {
            Workout first = FeedFixture.benchWorkout(UUID.randomUUID());
            Workout second = FeedFixture.benchWorkout(UUID.randomUUID());
            Set<UUID> expected = new HashSet<>(first.exerciseIds());
            expected.addAll(second.exerciseIds());

            assertThat(new Workouts(List.of(first, second, first)).exerciseIds())
                    .isEqualTo(expected);
        }

        @Test
        @DisplayName("기록이 없으면 비어 있다")
        void emptyWhenNoWorkouts() {
            assertThat(new Workouts(List.of()).exerciseIds()).isEmpty();
        }
    }
}
