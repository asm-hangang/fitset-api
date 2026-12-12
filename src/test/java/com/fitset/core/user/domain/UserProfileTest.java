package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 프로필")
class UserProfileTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    @Nested
    @DisplayName("나이 제한을 검사할 때")
    class AgeLimit {

        @Test
        @DisplayName("생일이 14년 전 오늘이면 만든다")
        void createdWhenBirthdayFourteenYearsAgoToday() {
            // given
            LocalDate birthDate = TODAY.minusYears(14);

            // when & then
            assertThatCode(() -> profileOf(birthDate)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("생일이 14년 전 내일이면 PROFILE_UNDER_AGE 예외가 발생한다")
        void underAgeWhenBirthdayFourteenYearsAgoTomorrow() {
            // given
            LocalDate birthDate = TODAY.minusYears(14).plusDays(1);

            // when & then
            assertThatThrownBy(() -> profileOf(birthDate))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        @DisplayName("만 120세까지는 만들고 121세면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOlderThanHundredTwenty() {
            assertThatCode(() -> profileOf(TODAY.minusYears(120))).doesNotThrowAnyException();
            assertThatThrownBy(() -> profileOf(TODAY.minusYears(121)))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("수정으로도 14세 미만 생년월일을 넣을 수 없다")
        void underAgeOnUpdateToo() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate underAge = TODAY.minusYears(13);

            // when & then
            assertThatThrownBy(() -> profile.updateProfile(
                            new UserProfile.Details(
                                    new Nickname("헬린이"),
                                    new ProfileImageUrl("https://placehold.co/200x200?text=P"),
                                    Gender.MALE,
                                    underAge,
                                    new BigDecimal("175.0"),
                                    WorkoutGoal.STRENGTH,
                                    Level.BEGINNER),
                            TODAY))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_UNDER_AGE);
        }

        @Test
        @DisplayName("수정하면 새 값으로 바뀐다")
        void appliesNewValuesOnUpdate() {
            // given
            UserProfile profile = profileOf(UserProfileFixture.BIRTH_DATE);
            LocalDate birthDate = TODAY.minusYears(20);

            // when
            profile.updateProfile(
                    new UserProfile.Details(
                            new Nickname("득근러"),
                            new ProfileImageUrl("https://placehold.co/200x200?text=Q"),
                            Gender.FEMALE,
                            birthDate,
                            new BigDecimal("162.5"),
                            WorkoutGoal.STRENGTH,
                            Level.INTERMEDIATE),
                    TODAY);

            // then
            assertThat(profile.getNickname().getValue()).isEqualTo("득근러");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(birthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo("162.5");
            assertThat(profile.getLevel()).isEqualTo(Level.INTERMEDIATE);
        }

        private UserProfile profileOf(LocalDate birthDate) {
            return new UserProfile(
                    UUID.randomUUID(),
                    new UserProfile.Details(
                            new Nickname("헬린이"),
                            new ProfileImageUrl("https://placehold.co/200x200?text=P"),
                            Gender.MALE,
                            birthDate,
                            new BigDecimal("175.0"),
                            WorkoutGoal.STRENGTH,
                            Level.BEGINNER),
                    TODAY);
        }
    }

    @Nested
    @DisplayName("키를 검사할 때")
    class HeightRange {

        @Test
        @DisplayName("100cm·250cm 경계값은 만든다")
        void createdAtBounds() {
            assertThatCode(() -> profileOf(new BigDecimal("100.0"))).doesNotThrowAnyException();
            assertThatCode(() -> profileOf(new BigDecimal("250.0"))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("100cm 미만이거나 250cm 을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOutOfRange() {
            assertThatThrownBy(() -> profileOf(new BigDecimal("99.9")))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> profileOf(new BigDecimal("250.1")))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("수정으로도 범위 밖 키를 넣을 수 없다")
        void outOfRangeOnUpdateToo() {
            UserProfile profile = profileOf(new BigDecimal("175.0"));

            assertThatThrownBy(() -> profile.updateProfile(
                            new UserProfile.Details(
                                    new Nickname("헬린이"),
                                    new ProfileImageUrl("https://placehold.co/200x200?text=P"),
                                    Gender.MALE,
                                    UserProfileFixture.BIRTH_DATE,
                                    new BigDecimal("99.9"),
                                    WorkoutGoal.STRENGTH,
                                    Level.BEGINNER),
                            TODAY))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        private UserProfile profileOf(BigDecimal height) {
            return new UserProfile(
                    UUID.randomUUID(),
                    new UserProfile.Details(
                            new Nickname("헬린이"),
                            new ProfileImageUrl("https://placehold.co/200x200?text=P"),
                            Gender.MALE,
                            UserProfileFixture.BIRTH_DATE,
                            height,
                            WorkoutGoal.STRENGTH,
                            Level.BEGINNER),
                    TODAY);
        }
    }
}
