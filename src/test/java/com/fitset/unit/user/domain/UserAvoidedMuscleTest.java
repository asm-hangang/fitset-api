package com.fitset.unit.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.user.domain.UserAvoidedMuscle;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserAvoidedMuscleTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    class 사용자는_기피_근육을_지정할_수_있다 {

        @Test
        void 유효한_값이면_필드가_채워진다() {
            // given
            Muscle chest = Muscle.create("chest", "가슴");

            // when
            UserAvoidedMuscle avoided = UserAvoidedMuscle.create(USER_ID, chest);

            // then
            assertThat(avoided.getUserId()).isEqualTo(USER_ID);
            assertThat(avoided.getMuscle()).isEqualTo(chest);
        }

        @Test
        void userId가_없으면_INVALID_REQUEST_예외() {
            // given
            Muscle chest = Muscle.create("chest", "가슴");

            // when & then
            assertThatThrownBy(() -> UserAvoidedMuscle.create(null, chest))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void muscle이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserAvoidedMuscle.create(USER_ID, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
