package com.fitset.workouttemplate.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.workouttemplate.WorkoutTemplateFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutTemplateTest {

    private WorkoutTemplate 루틴(UUID ownerId) {
        return WorkoutTemplateFixture.chestTemplateRequest(UUID.randomUUID()).toWorkoutTemplate(ownerId);
    }

    @Nested
    class 사용자는_본인_루틴만_조회할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            WorkoutTemplate workoutTemplate = 루틴(UUID.randomUUID());

            assertThatThrownBy(() -> workoutTemplate.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            WorkoutTemplate workoutTemplate = 루틴(ownerId);

            assertThatCode(() -> workoutTemplate.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }
}
