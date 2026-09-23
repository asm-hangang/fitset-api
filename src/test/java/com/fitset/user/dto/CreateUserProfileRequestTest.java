package com.fitset.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 빈 값·존재 규칙은 도메인이 아니라 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
class CreateUserProfileRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static CreateUserProfileRequest 요청(String nickname, String profileImageUrl, Gender gender) {
        return 요청(nickname, profileImageUrl, gender, new BigDecimal("72.4"));
    }

    private static CreateUserProfileRequest 요청(
            String nickname,
            String profileImageUrl,
            Gender gender,
            BigDecimal weight
    ) {
        return new CreateUserProfileRequest(nickname, profileImageUrl, gender, LocalDate.of(1998, 3, 21),
                new BigDecimal("175.5"), weight, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    @Nested
    class 프로필은_모든_값이_있어야_한다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(요청("헬창러", "https://cdn.fitset.app/p1.webp", Gender.MALE))).isEmpty();
        }

        @Test
        void 닉네임이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(" ", "https://cdn.fitset.app/p1.webp", Gender.MALE))).isNotEmpty();
        }

        @Test
        void 프로필_이미지가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청("헬창러", " ", Gender.MALE))).isNotEmpty();
        }

        @Test
        void 성별이_없으면_거른다() {
            assertThat(VALIDATOR.validate(요청("헬창러", "https://cdn.fitset.app/p1.webp", null))).isNotEmpty();
        }

        @Test
        void 체중이_없으면_거른다() {
            assertThat(VALIDATOR.validate(요청("헬창러", "https://cdn.fitset.app/p1.webp", Gender.MALE, null)))
                    .isNotEmpty();
        }

        @Test
        void 체중이_0_이하면_거른다() {
            assertThat(VALIDATOR.validate(요청("헬창러", "https://cdn.fitset.app/p1.webp", Gender.MALE, BigDecimal.ZERO)))
                    .isNotEmpty();
        }
    }
}
