package com.fitset.unit.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.profile.Gender;
import com.fitset.user.profile.Level;
import com.fitset.user.profile.UserProfile;
import com.fitset.user.profile.UserProfileRequest;
import com.fitset.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserProfileTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String NICKNAME = "헬창러";
    private static final String IMAGE_URL = "https://cdn.fitset.app/profiles/p1.webp";
    private static final LocalDate BIRTH_DATE = LocalDate.of(1998, 3, 21);
    private static final BigDecimal HEIGHT_CM = new BigDecimal("175.5");

    private static UserProfile 기본_프로필() {
        return UserProfile.create(USER_ID, new UserProfileRequest(
                NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE));
    }

    @Nested
    class 사용자는_온보딩에서_프로필을_생성할_수_있다 {

        @Test
        void 유효한_값이면_필드가_채워진다() {
            // when
            UserProfile profile = 기본_프로필();

            // then
            assertThat(profile.getUserId()).isEqualTo(USER_ID);
            assertThat(profile.getNickname()).isEqualTo(NICKNAME);
            assertThat(profile.getProfileImageUrl()).isEqualTo(IMAGE_URL);
            assertThat(profile.getGender()).isEqualTo(Gender.MALE);
            assertThat(profile.getBirthDate()).isEqualTo(BIRTH_DATE);
            assertThat(profile.getHeightCm()).isEqualByComparingTo(HEIGHT_CM);
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.HYPERTROPHY);
            assertThat(profile.getLevel()).isEqualTo(Level.INTERMEDIATE);
        }

        @Test
        void workoutGoal이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.FEMALE, BIRTH_DATE, HEIGHT_CM, null, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void level이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.FEMALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void userId가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(null, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY,
                    Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void nickname이_비어있으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    " ", IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void profileImageUrl이_비어있으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, " ", Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void gender가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, null, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void birthDate가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, null, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void heightCm이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> UserProfile.create(USER_ID, new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, null, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_프로필을_전체_교체할_수_있다 {

        @Test
        void 유효한_값이면_모든_필드가_교체된다() {
            // given
            UserProfile profile = 기본_프로필();

            // when
            profile.replaceSnapshot(new UserProfileRequest(
                    "벌크왕", "https://cdn.fitset.app/profiles/p2.webp", Gender.FEMALE, LocalDate.of(2000, 1, 2),
                    new BigDecimal("162.0"), WorkoutGoal.WEIGHT_LOSS, Level.BEGINNER));

            // then
            assertThat(profile.getNickname()).isEqualTo("벌크왕");
            assertThat(profile.getProfileImageUrl()).isEqualTo("https://cdn.fitset.app/profiles/p2.webp");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(LocalDate.of(2000, 1, 2));
            assertThat(profile.getHeightCm()).isEqualByComparingTo(new BigDecimal("162.0"));
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.WEIGHT_LOSS);
            assertThat(profile.getLevel()).isEqualTo(Level.BEGINNER);
        }

        @Test
        void workoutGoal이_없으면_INVALID_REQUEST_예외() {
            // given
            UserProfile profile = 기본_프로필();

            // when & then
            assertThatThrownBy(() -> profile.replaceSnapshot(new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, null, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void level이_없으면_INVALID_REQUEST_예외() {
            // given
            UserProfile profile = 기본_프로필();

            // when & then
            assertThatThrownBy(() -> profile.replaceSnapshot(new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 교체할_소유자는_바뀌지_않는다() {
            // given
            UserProfile profile = 기본_프로필();

            // when
            profile.replaceSnapshot(new UserProfileRequest(
                    "벌크왕", IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM,
                    WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE));

            // then
            assertThat(profile.getUserId()).isEqualTo(USER_ID);
        }

        @Test
        void nickname이_비어있으면_INVALID_REQUEST_예외() {
            // given
            UserProfile profile = 기본_프로필();

            // when & then
            assertThatThrownBy(() -> profile.replaceSnapshot(new UserProfileRequest(
                    " ", IMAGE_URL, Gender.MALE, BIRTH_DATE, HEIGHT_CM, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void heightCm이_없으면_INVALID_REQUEST_예외() {
            // given
            UserProfile profile = 기본_프로필();

            // when & then
            assertThatThrownBy(() -> profile.replaceSnapshot(new UserProfileRequest(
                    NICKNAME, IMAGE_URL, Gender.MALE, BIRTH_DATE, null, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
