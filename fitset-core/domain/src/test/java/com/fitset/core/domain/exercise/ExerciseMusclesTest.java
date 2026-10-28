package com.fitset.core.domain.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseMusclesTest {

    private final UUID benchId = UUID.randomUUID();
    private final UUID dipsId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();
    private final UUID shoulderId = UUID.randomUUID();

    @Nested
    class 종목은_주동근과_협력근을_겹치지_않게_가진다 {

        @Test
        void 주동근과_협력근으로_매핑을_만든다() {
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.of(benchId, List.of(chestId), List.of(tricepsId));

            assertThat(exerciseMuscles.values())
                    .extracting(ExerciseMuscle::getExerciseId, ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(
                            tuple(benchId, chestId, MuscleRole.PRIMARY),
                            tuple(benchId, tricepsId, MuscleRole.SECONDARY));
        }

        @Test
        void 같은_근육이_주동근과_협력근에_함께_있으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> ExerciseMuscles.of(benchId, List.of(chestId), List.of(chestId, tricepsId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 종목별_역할별로_근육을_찾는다 {

        private final ExerciseMuscles exerciseMuscles = new ExerciseMuscles(List.of(
                new ExerciseMuscle(benchId, chestId, MuscleRole.PRIMARY),
                new ExerciseMuscle(benchId, tricepsId, MuscleRole.SECONDARY),
                new ExerciseMuscle(benchId, shoulderId, MuscleRole.SECONDARY),
                new ExerciseMuscle(dipsId, tricepsId, MuscleRole.PRIMARY)));

        @Test
        void 한_종목의_매핑만_고른다() {
            assertThat(exerciseMuscles.ofExercise(dipsId))
                    .extracting(ExerciseMuscle::getMuscleId)
                    .containsExactly(tricepsId);
        }

        @Test
        void 한_종목의_역할별_근육_id_를_고른다() {
            assertThat(exerciseMuscles.muscleIdsOf(benchId, MuscleRole.PRIMARY)).containsExactly(chestId);
            assertThat(exerciseMuscles.muscleIdsOf(benchId, MuscleRole.SECONDARY)).containsExactly(tricepsId, shoulderId);
        }

        @Test
        void 매핑된_근육_id_를_겹치지_않게_모은다() {
            assertThat(exerciseMuscles.muscleIds()).containsExactlyInAnyOrder(chestId, tricepsId, shoulderId);
        }

        @Test
        void 매핑이_없는_종목이면_비어_있다() {
            assertThat(exerciseMuscles.ofExercise(UUID.randomUUID())).isEmpty();
        }
    }
}
