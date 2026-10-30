package com.fitset.api.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.user.profile.dto.CreateUserProfileRequest;
import com.fitset.api.user.profile.dto.CreateUserProfileResponse;
import com.fitset.api.user.profile.dto.UpdateUserProfileRequest;
import com.fitset.api.user.profile.dto.UserProfileResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks ProfileService profileService;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_자기_프로필을_조회할_수_있다 {

        @Test
        void 저장된_프로필의_값이_그대로_붙는다() {
            // given
            UUID profileId = UUID.randomUUID();
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            ReflectionTestUtils.setField(profile, "id", profileId);
            given(userProfileRepository.findByUserId(loginUserId)).willReturn(Optional.of(profile));

            // when
            UserProfileResponse response = profileService.getProfile(loginUserId);

            // then
            assertThat(response.id()).isEqualTo(profileId);
            assertThat(response.nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(response.profileImageUrl()).isEqualTo(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(response.gender()).isEqualTo(Gender.MALE);
            assertThat(response.birthDate()).isEqualTo(UserProfileFixture.BIRTH_DATE);
            assertThat(response.height()).isEqualByComparingTo(UserProfileFixture.HEIGHT);
            assertThat(response.workoutGoal()).isEqualTo(WorkoutGoal.HYPERTROPHY);
            assertThat(response.level()).isEqualTo(Level.INTERMEDIATE);
        }
    }

    @Nested
    class 사용자는_프로필을_처음_한_번_만들_수_있다 {

        private final BigDecimal weight = new BigDecimal("72.50");

        private CreateUserProfileRequest 요청() {
            return new CreateUserProfileRequest(UserProfileFixture.NICKNAME,
                    UserProfileFixture.PROFILE_IMAGE_URL, Gender.MALE, UserProfileFixture.BIRTH_DATE,
                    UserProfileFixture.HEIGHT, weight, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
        }

        @Test
        void 이미_프로필이_있으면_PROFILE_ALREADY_EXISTS_예외이고_아무것도_저장하지_않는다() {
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(true);

            assertThatThrownBy(() -> profileService.createProfile(loginUserId, 요청()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_ALREADY_EXISTS);
            verify(userProfileRepository, never()).save(any());
            verify(bodyWeightHistoryRepository, never()).save(any());
        }

        @Test
        void 처음이면_첫_체중_기록과_함께_저장하고_프로필_id_를_돌려준다() {
            // given
            UUID profileId = UUID.randomUUID();
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.save(any())).willAnswer(invocation -> {
                UserProfile profile = invocation.getArgument(0);
                ReflectionTestUtils.setField(profile, "id", profileId);
                return profile;
            });

            // when
            CreateUserProfileResponse response = profileService.createProfile(loginUserId, 요청());

            // then
            assertThat(response.profileId()).isEqualTo(profileId);
            ArgumentCaptor<UserProfile> profileCaptor = ArgumentCaptor.forClass(UserProfile.class);
            verify(userProfileRepository).save(profileCaptor.capture());
            assertThat(profileCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(profileCaptor.getValue().getNickname()).isEqualTo(UserProfileFixture.NICKNAME);
            ArgumentCaptor<BodyWeightHistory> historyCaptor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(historyCaptor.getValue().getWeight()).isEqualByComparingTo(weight);
        }
    }

    @Nested
    class 사용자는_자기_프로필을_수정할_수_있다 {

        @Test
        void 조회한_프로필에_새_값이_적용된다() {
            // given
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            given(userProfileRepository.findByUserId(loginUserId)).willReturn(Optional.of(profile));
            LocalDate newBirthDate = LocalDate.of(2000, 1, 1);
            BigDecimal newHeight = new BigDecimal("180.0");

            // when
            profileService.updateProfile(loginUserId, new UpdateUserProfileRequest("새닉네임",
                    "https://cdn.fitset.app/profiles/p2.webp", Gender.FEMALE, newBirthDate, newHeight,
                    WorkoutGoal.STRENGTH, Level.ADVANCED));

            // then
            assertThat(profile.getNickname()).isEqualTo("새닉네임");
            assertThat(profile.getProfileImageUrl()).isEqualTo("https://cdn.fitset.app/profiles/p2.webp");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(newBirthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo(newHeight);
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.STRENGTH);
            assertThat(profile.getLevel()).isEqualTo(Level.ADVANCED);
        }
    }
}
