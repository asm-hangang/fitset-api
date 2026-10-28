package com.fitset.core.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserProfileTest {

    @Nested
    class 만_14세_미만은_프로필을_만들거나_고칠_수_없다 {

        @Test
        void 생일이_14년_전_오늘이면_만든다() {
            // given
            LocalDate birthDate = LocalDate.now().minusYears(14);

            // when & then
            assertThatCode(() -> profileOf(birthDate)).doesNotThrowAnyException();
        }

        @Test
        void 생일이_14년_전_내일이면_PROFILE_UNDER_AGE() {
            // given
            LocalDate birthDate = LocalDate.now().minusYears(14).plusDays(1);

            // when & then
            assertThatThrownBy(() -> profileOf(birthDate))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        void 수정으로도_14세_미만_생년월일을_넣을_수_없다() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate underAge = LocalDate.now().minusYears(13);

            // when & then
            assertThatThrownBy(() -> profile.apply("헬린이", "https://img.test/p.png", Gender.MALE, underAge,
                    new BigDecimal("175.0"), WorkoutGoal.STRENGTH, Level.BEGINNER))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        void 수정하면_새_값으로_바뀐다() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate birthDate = LocalDate.now().minusYears(20);

            // when
            profile.apply("득근러", "https://img.test/q.png", Gender.FEMALE, birthDate,
                    new BigDecimal("162.5"), WorkoutGoal.STRENGTH, Level.INTERMEDIATE);

            // then
            assertThat(profile.getNickname()).isEqualTo("득근러");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(birthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo("162.5");
            assertThat(profile.getLevel()).isEqualTo(Level.INTERMEDIATE);
        }

        private UserProfile profileOf(LocalDate birthDate) {
            return new UserProfile(UUID.randomUUID(), "헬린이", "https://img.test/p.png", Gender.MALE, birthDate,
                    new BigDecimal("175.0"), WorkoutGoal.STRENGTH, Level.BEGINNER);
        }
    }
}
