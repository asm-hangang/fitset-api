package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 종목 목록")
class ExercisesTest {
    @Nested
    @DisplayName("요청한 종목을 확인할 때")
    class Verify {

        @Test
        @DisplayName("요청과 조회 개수가 같더라도 ID가 다르면 거절한다")
        void rejectsMissingId() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID(), UUID.randomUUID());
            Exercises exercises = new Exercises(List.of(exercise));
            UUID missing = UUID.randomUUID();
            assertThatThrownBy(() -> exercises.verifyContainsAll(Set.of(missing)))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            assertThatThrownBy(() -> exercises.typeOf(missing)).isInstanceOf(FitsetClientErrorException.class);
            assertThat(exercises.typeOf(exercise.getId())).isEqualTo(exercise.getExerciseType());
        }
    }
}
