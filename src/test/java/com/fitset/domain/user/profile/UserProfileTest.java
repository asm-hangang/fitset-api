package com.fitset.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 프로필")
class UserProfileTest {

    @Nested
    @DisplayName("나이 제한을 검사할 때")
    class AgeLimit {

        @Test
        @DisplayName("생일이 14년 전 오늘이면 만든다")
        void createdWhenBirthdayFourteenYearsAgoToday() {
            // given
            LocalDate birthDate = LocalDate.now().minusYears(14);

            // when & then
            assertThatCode(() -> profileOf(birthDate)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("생일이 14년 전 내일이면 PROFILE_UNDER_AGE 예외가 발생한다")
        void underAgeWhenBirthdayFourteenYearsAgoTomorrow() {
            // given
            LocalDate birthDate = LocalDate.now().minusYears(14).plusDays(1);

            // when & then
            assertThatThrownBy(() -> profileOf(birthDate))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        @DisplayName("수정으로도 14세 미만 생년월일을 넣을 수 없다")
        void underAgeOnUpdateToo() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate underAge = LocalDate.now().minusYears(13);

            // when & then
            assertThatThrownBy(() -> profile.apply(new Nickname("헬린이"), "https://img.test/p.png", Gender.MALE, underAge,
                    new BigDecimal("175.0"), WorkoutGoal.STRENGTH, Level.BEGINNER))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        @DisplayName("수정하면 새 값으로 바뀐다")
        void appliesNewValuesOnUpdate() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate birthDate = LocalDate.now().minusYears(20);

            // when
            profile.apply(new Nickname("득근러"), "https://img.test/q.png", Gender.FEMALE, birthDate,
                    new BigDecimal("162.5"), WorkoutGoal.STRENGTH, Level.INTERMEDIATE);

            // then
            assertThat(profile.getNickname().getValue()).isEqualTo("득근러");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(birthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo("162.5");
            assertThat(profile.getLevel()).isEqualTo(Level.INTERMEDIATE);
        }

        private UserProfile profileOf(LocalDate birthDate) {
            return new UserProfile(UUID.randomUUID(), new Nickname("헬린이"), "https://img.test/p.png", Gender.MALE, birthDate,
                    new BigDecimal("175.0"), WorkoutGoal.STRENGTH, Level.BEGINNER);
        }
    }
}
