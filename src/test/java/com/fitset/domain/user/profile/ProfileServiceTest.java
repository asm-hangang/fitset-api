package com.fitset.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.CreateUserProfileRequest;
import com.fitset.api.dto.CreateUserProfileResponse;
import com.fitset.api.dto.UpdateUserProfileRequest;
import com.fitset.api.dto.UserProfileResponse;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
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
@DisplayName("프로필 서비스")
class ProfileServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks ProfileService profileService;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    @DisplayName("프로필을 조회할 때")
    class GetProfile {

        @Test
        @DisplayName("저장된 프로필의 값이 그대로 붙는다")
        void returnsSavedProfileValues() {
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
    @DisplayName("프로필을 만들 때")
    class CreateProfile {

        private final BigDecimal weight = new BigDecimal("72.50");

        private CreateUserProfileRequest createRequest() {
            return new CreateUserProfileRequest(UserProfileFixture.NICKNAME,
                    UserProfileFixture.PROFILE_IMAGE_URL, Gender.MALE, UserProfileFixture.BIRTH_DATE,
                    UserProfileFixture.HEIGHT, weight, WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
        }

        @Test
        @DisplayName("이미 프로필이 있으면 PROFILE_ALREADY_EXISTS 예외가 발생하고 아무것도 저장하지 않는다")
        void alreadyExistsAndNothingSaved() {
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(true);

            assertThatThrownBy(() -> profileService.createProfile(loginUserId, createRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_ALREADY_EXISTS);
            verify(userProfileRepository, never()).save(any());
            verify(bodyWeightHistoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("처음이면 첫 체중 기록과 함께 저장하고 프로필 id 를 돌려준다")
        void savesWithFirstBodyWeightAndReturnsId() {
            // given
            UUID profileId = UUID.randomUUID();
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.save(any())).willAnswer(invocation -> {
                UserProfile profile = invocation.getArgument(0);
                ReflectionTestUtils.setField(profile, "id", profileId);
                return profile;
            });

            // when
            CreateUserProfileResponse response = profileService.createProfile(loginUserId, createRequest());

            // then
            assertThat(response.profileId()).isEqualTo(profileId);
            ArgumentCaptor<UserProfile> profileCaptor = ArgumentCaptor.forClass(UserProfile.class);
            verify(userProfileRepository).save(profileCaptor.capture());
            assertThat(profileCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(profileCaptor.getValue().getNickname().getValue()).isEqualTo(UserProfileFixture.NICKNAME);
            ArgumentCaptor<BodyWeightHistory> historyCaptor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(historyCaptor.getValue().getWeight()).isEqualByComparingTo(weight);
        }
    }

    @Nested
    @DisplayName("프로필을 수정할 때")
    class UpdateProfile {

        @Test
        @DisplayName("조회한 프로필에 새 값이 적용된다")
        void appliesNewValuesToProfile() {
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
            assertThat(profile.getNickname().getValue()).isEqualTo("새닉네임");
            assertThat(profile.getProfileImageUrl()).isEqualTo("https://cdn.fitset.app/profiles/p2.webp");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(newBirthDate);
            assertThat(profile.getHeight()).isEqualByComparingTo(newHeight);
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.STRENGTH);
            assertThat(profile.getLevel()).isEqualTo(Level.ADVANCED);
        }
    }
}
