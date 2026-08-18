package com.fitset.routine.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.routine.RoutineFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoutineTest {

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
}
