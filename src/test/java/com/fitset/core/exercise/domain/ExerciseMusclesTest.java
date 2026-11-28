package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목 근육 묶음")
class ExerciseMusclesTest {

    private final UUID benchId = UUID.randomUUID();
    private final UUID dipsId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();
    private final UUID shoulderId = UUID.randomUUID();

    @Nested
    @DisplayName("주동근과 협력근으로 만들 때")
    class Of {

        @Test
        @DisplayName("주동근과 협력근으로 매핑을 만든다")
        void createsMappingsFromPrimaryAndSecondary() {
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.of(benchId, List.of(chestId), List.of(tricepsId));

            assertThat(exerciseMuscles.values())
                    .extracting(ExerciseMuscle::getExerciseId, ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(
                            tuple(benchId, chestId, MuscleRole.PRIMARY),
                            tuple(benchId, tricepsId, MuscleRole.SECONDARY));
        }

        @Test
        @DisplayName("같은 근육이 주동근과 협력근에 함께 있으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenMuscleInBothRoles() {
            assertThatThrownBy(() -> ExerciseMuscles.of(benchId, List.of(chestId), List.of(chestId, tricepsId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("종목별·역할별로 근육을 찾을 때")
    class Lookup {

        private final ExerciseMuscles exerciseMuscles = new ExerciseMuscles(List.of(
                new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                new ExerciseMuscle(benchId, tricepsId, MuscleRole.SECONDARY),
                new ExerciseMuscle(benchId, shoulderId, MuscleRole.SECONDARY),
                new ExerciseMuscle(dipsId, tricepsId, MuscleRole.PRIMARY)));

        @Test
        @DisplayName("한 종목의 매핑만 고른다")
        void picksMappingsOfOneExercise() {
            assertThat(exerciseMuscles.ofExercise(dipsId))
                    .extracting(ExerciseMuscle::getMuscleId)
                    .containsExactly(tricepsId);
        }

        @Test
        @DisplayName("한 종목의 역할별 근육 id 를 고른다")
        void picksMuscleIdsByRole() {
            assertThat(exerciseMuscles.muscleIdsOf(benchId, MuscleRole.PRIMARY)).containsExactly(chestId);
            assertThat(exerciseMuscles.muscleIdsOf(benchId, MuscleRole.SECONDARY))
                    .containsExactly(tricepsId, shoulderId);
        }

        @Test
        @DisplayName("매핑된 근육 id 를 겹치지 않게 모은다")
        void collectsDistinctMuscleIds() {
            assertThat(exerciseMuscles.muscleIds()).containsExactlyInAnyOrder(chestId, tricepsId, shoulderId);
        }

        @Test
        @DisplayName("매핑이 없는 종목이면 비어 있다")
        void emptyWhenNoMapping() {
            assertThat(exerciseMuscles.ofExercise(UUID.randomUUID())).isEmpty();
        }
    }
}
