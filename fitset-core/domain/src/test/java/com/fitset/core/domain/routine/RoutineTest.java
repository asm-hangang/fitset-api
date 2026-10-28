package com.fitset.core.domain.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoutineTest {

    private Routine 루틴(UUID ownerId) {
        return new Routine(ownerId, UUID.randomUUID(), "가슴·삼두 루틴 A", false);
    }

    @Nested
    class 사용자는_본인_루틴만_조회할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            Routine routine = 루틴(UUID.randomUUID());

            assertThatThrownBy(() -> routine.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Routine routine = 루틴(ownerId);

            assertThatCode(() -> routine.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 루틴은_종목을_100개까지_담는다 {

        @Test
        void 백_개까지는_담긴다() {
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);

            assertThatCode(() -> {
                for (int i = 0; i < 100; i++) {
                    routine.addExercise(UUID.randomUUID());
                }
            }).doesNotThrowAnyException();
        }

        @Test
        void 백한_번째_종목은_INVALID_REQUEST_예외() {
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);
            for (int i = 0; i < 100; i++) {
                routine.addExercise(UUID.randomUUID());
            }

            assertThatThrownBy(() -> routine.addExercise(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 종목은_세트를_100개까지_담는다 {

        @Test
        void 백한_번째_세트는_INVALID_REQUEST_예외() {
            RoutineExercise exercise = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false)
                    .addExercise(UUID.randomUUID());
            for (int i = 0; i < 100; i++) {
                exercise.addSet(BigDecimal.ZERO, 10, 0);
            }

            assertThatThrownBy(() -> exercise.addSet(BigDecimal.ZERO, 10, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 세트_계획값은_음수가_아니면_된다 {

        private RoutineExercise 종목() {
            return new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false)
                    .addExercise(UUID.randomUUID());
        }

        @Test
        void 무게가_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(new BigDecimal("-1.00"), 10, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 횟수가_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(BigDecimal.ZERO, -1, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 목표_시간이_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 종목().addSet(BigDecimal.ZERO, 10, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 전부_0이면_통과한다() {
            assertThatCode(() -> 종목().addSet(BigDecimal.ZERO, 0, 0)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 지운_루틴은_다시_만들_수_없다 {

        @Test
        void 지웠으면_ROUTINE_DELETED_예외() {
            Routine routine = 루틴(UUID.randomUUID());
            routine.delete();

            assertThatThrownBy(routine::verifyNotDeleted)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
        }

        @Test
        void 지우지_않았으면_통과한다() {
            Routine routine = 루틴(UUID.randomUUID());

            assertThatCode(routine::verifyNotDeleted).doesNotThrowAnyException();
        }
    }

    @Nested
    class 루틴을_고치면_이름과_종목_세트를_새_내용으로_바꾼다 {

        @Test
        void 새_루틴의_이름_AI_생성_여부_종목_세트를_그대로_옮긴다() {
            // given
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);
            routine.addExercise(UUID.randomUUID()).addSet(new BigDecimal("60.00"), 10, 0);
            UUID squatId = UUID.randomUUID();
            UUID plankId = UUID.randomUUID();
            Routine source = new Routine(UUID.randomUUID(), UUID.randomUUID(), "하체 루틴", true);
            RoutineExercise squat = source.addExercise(squatId);
            squat.addSet(new BigDecimal("100.00"), 5, 0);
            squat.addSet(new BigDecimal("90.00"), 8, 0);
            source.addExercise(plankId).addSet(BigDecimal.ZERO, 0, 60);

            // when
            routine.replaceWith(source);

            // then
            assertThat(routine.getName()).isEqualTo("하체 루틴");
            assertThat(routine.isAiGenerated()).isTrue();
            assertThat(routine.exerciseIds()).containsExactlyInAnyOrder(squatId, plankId);
            assertThat(routine.setCount()).isEqualTo(3);
            assertThat(routine.getExercises().getFirst().getSets())
                    .extracting(RoutineSet::getDefaultWeight, RoutineSet::getTargetReps)
                    .containsExactly(tuple(new BigDecimal("100.00"), 5), tuple(new BigDecimal("90.00"), 8));
        }
    }
}
