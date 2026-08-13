package com.fitset.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.routine.RoutineFixture;
import com.fitset.routine.Routine;
import com.fitset.routine.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.RoutineCommitRequest;
import com.fitset.routine.RoutineSet;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoutineTest {

    private InnerExerciseRequest planOf(List<InnerSetRequest> sets) {
        return new InnerExerciseRequest(UUID.randomUUID(), sets);
    }

    private void create(List<InnerExerciseRequest> plans) {
        Routine.create(UUID.randomUUID(), new RoutineCommitRequest("루틴", false, plans));
    }

    private InnerSetRequest weightSet() {
        return new InnerSetRequest(new BigDecimal("60.00"), 10, null);
    }

    @Nested
    class 사용자는_본인_루틴만_조회할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            Routine routine = RoutineFixture.routineNamed(UUID.randomUUID(), "가슴·삼두 루틴 A");

            assertThatThrownBy(() -> routine.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Routine routine = RoutineFixture.routineNamed(ownerId, "가슴·삼두 루틴 A");

            assertThatCode(() -> routine.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 루틴은_종목을_1개_이상_100개_이하로_가진다 {


    }

    @Nested
    class 종목은_세트를_1개_이상_100개_이하로_가진다 {


    }

    @Nested
    class 세트_계획값은_종목_타입과_무관하게_0_이상이면_된다 {

        @Test
        void 보내지_않은_계획값은_0으로_채운다() {
            Routine routine = Routine.create(UUID.randomUUID(), new RoutineCommitRequest("루틴", false,
                    List.of(planOf(List.of(new InnerSetRequest(null, null, null))))));

            RoutineSet stored = routine.getExercises().getFirst().getSets().getFirst();
            assertThat(stored.getDefaultWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(stored.getTargetReps()).isZero();
            assertThat(stored.getTargetDurationSeconds()).isZero();
        }

        @Test
        void 종목_타입에_맞지_않는_계획값만_보내도_통과한다() {
            assertThatCode(() -> create(List.of(planOf(List.of(new InnerSetRequest(null, 15, null))))))
                    .doesNotThrowAnyException();
        }



    }
}
