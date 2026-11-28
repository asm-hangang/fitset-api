package com.fitset.core.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 체중 양수 규칙은 BodyWeightHistoryTest 가 덮는다.
 */
@DisplayName("프로필 생성 요청")
class CreateUserProfileRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static CreateUserProfileRequest request(String nickname, String profileImageUrl, Gender gender) {
        return request(nickname, profileImageUrl, gender, new BigDecimal("72.4"));
    }

    private static CreateUserProfileRequest request(
            String nickname, String profileImageUrl, Gender gender, BigDecimal weight) {
        return new CreateUserProfileRequest(
                nickname,
                profileImageUrl,
                gender,
                LocalDate.of(1998, 3, 21),
                new BigDecimal("175.5"),
                weight,
                WorkoutGoal.HYPERTROPHY,
                Level.INTERMEDIATE);
    }

    @Nested
    @DisplayName("필수 값을 검증할 때")
    class RequiredValues {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(request("헬창러", "https://placehold.co/200x200?text=P1", Gender.MALE)))
                    .isEmpty();
        }

        @Test
        @DisplayName("닉네임이 비면 거른다")
        void rejectsBlankNickname() {
            assertThat(VALIDATOR.validate(request(" ", "https://placehold.co/200x200?text=P1", Gender.MALE)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("프로필 이미지가 비면 거른다")
        void rejectsBlankProfileImage() {
            assertThat(VALIDATOR.validate(request("헬창러", " ", Gender.MALE))).isNotEmpty();
        }

        @Test
        @DisplayName("성별이 없으면 거른다")
        void rejectsMissingGender() {
            assertThat(VALIDATOR.validate(request("헬창러", "https://placehold.co/200x200?text=P1", null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("체중이 없으면 거른다")
        void rejectsMissingWeight() {
            assertThat(VALIDATOR.validate(request("헬창러", "https://placehold.co/200x200?text=P1", Gender.MALE, null)))
                    .isNotEmpty();
        }
    }
}
