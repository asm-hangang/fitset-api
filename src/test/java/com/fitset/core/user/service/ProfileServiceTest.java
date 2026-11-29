package com.fitset.core.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.core.user.event.UserProfileChangedEvent;
import com.fitset.core.user.event.UserProfileCreatedEvent;
import com.fitset.core.user.infra.SlackSignupNotifier;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.NicknameReservationRedisRepository;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("프로필 서비스")
class ProfileServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    UserProfileRepository userProfileRepository;

    @Mock
    BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Mock
    NicknameReservationRedisRepository nicknameReservationRedisRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @Mock
    SlackSignupNotifier slackSignupNotifier;

    @Mock
    UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Mock
    UserSettingRepository userSettingRepository;

    @InjectMocks
    ProfileService profileService;

    private final UUID loginUserId = UUID.randomUUID();
    private final Nickname nickname = new Nickname(UserProfileFixture.NICKNAME);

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
            assertThat(response.nickname()).isEqualTo(UserProfileFixture.nicknameOf(loginUserId));
            assertThat(response.profileImageUrl()).isEqualTo(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(response.gender()).isEqualTo(Gender.MALE);
            assertThat(response.birthDate()).isEqualTo(UserProfileFixture.BIRTH_DATE);
            assertThat(response.height()).isEqualByComparingTo(UserProfileFixture.HEIGHT);
            assertThat(response.workoutGoal()).isEqualTo(WorkoutGoal.HYPERTROPHY);
            assertThat(response.level()).isEqualTo(Level.INTERMEDIATE);
        }
    }

    @Nested
    @DisplayName("닉네임 사용 가능 여부를 확인할 때")
    class GetNicknameAvailability {

        @Test
        @DisplayName("다른 사람이 프로필에 쓰는 닉네임이면 사용 불가이고 선점하지 않는다")
        void unavailableWhenUsedByOther() {
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(true);

            NicknameAvailabilityResponse response =
                    profileService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isFalse();
            verify(nicknameReservationRedisRepository, never()).reserve(any(), any());
        }

        @Test
        @DisplayName("다른 사람이 선점한 닉네임이면 사용 불가이고 선점하지 않는다")
        void unavailableWhenReservedByOther() {
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(false);
            given(nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(true);

            NicknameAvailabilityResponse response =
                    profileService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isFalse();
            verify(nicknameReservationRedisRepository, never()).reserve(any(), any());
        }

        @Test
        @DisplayName("아무도 쓰지 않으면 사용 가능이고 로그인 사용자 몫으로 선점한다")
        void availableAndReservedWhenFree() {
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(false);
            given(nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(false);

            NicknameAvailabilityResponse response =
                    profileService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isTrue();
            verify(nicknameReservationRedisRepository).reserve(nickname, loginUserId);
        }
    }

    @Nested
    @DisplayName("프로필을 만들 때")
    class CreateProfile {

        private final BigDecimal weight = new BigDecimal("72.50");

        private CreateUserProfileRequest createRequest() {
            return new CreateUserProfileRequest(
                    UserProfileFixture.NICKNAME,
                    UserProfileFixture.PROFILE_IMAGE_URL,
                    Gender.MALE,
                    UserProfileFixture.BIRTH_DATE,
                    UserProfileFixture.HEIGHT,
                    weight,
                    WorkoutGoal.HYPERTROPHY,
                    Level.INTERMEDIATE);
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
        @DisplayName("다른 사람이 쓰는 닉네임이면 NICKNAME_DUPLICATED 예외가 발생하고 아무것도 저장하지 않는다")
        void duplicatedWhenNicknameUsedByOther() {
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(true);

            assertThatThrownBy(() -> profileService.createProfile(loginUserId, createRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
            verify(userProfileRepository, never()).save(any());
            verify(bodyWeightHistoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("다른 사람이 선점한 닉네임이면 NICKNAME_DUPLICATED 예외가 발생하고 아무것도 저장하지 않는다")
        void duplicatedWhenNicknameReservedByOther() {
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(false);
            willThrow(new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED))
                    .given(nicknameReservationRedisRepository)
                    .verifyNotReservedByOther(nickname, loginUserId);

            assertThatThrownBy(() -> profileService.createProfile(loginUserId, createRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
            verify(userProfileRepository, never()).save(any());
        }

        @Test
        @DisplayName("처음이면 첫 체중 기록과 함께 저장하고 선점을 풀고 프로필 id 를 돌려준다")
        void savesWithFirstBodyWeightAndReturnsId() {
            // given
            UUID profileId = UUID.randomUUID();
            given(userProfileRepository.existsByUserId(loginUserId)).willReturn(false);
            given(userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId))
                    .willReturn(false);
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
            assertThat(profileCaptor.getValue().getNickname()).isEqualTo(nickname);
            ArgumentCaptor<BodyWeightHistory> historyCaptor = ArgumentCaptor.forClass(BodyWeightHistory.class);
            verify(bodyWeightHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(historyCaptor.getValue().getWeight()).isEqualByComparingTo(weight);
            verify(nicknameReservationRedisRepository).release(nickname);
            verify(eventPublisher).publishEvent(new UserProfileCreatedEvent(nickname.getValue()));
        }
    }

    @Nested
    @DisplayName("프로필 생성이 커밋됐을 때")
    class NotifySignedUp {

        @Test
        @DisplayName("가입한 닉네임을 슬랙으로 알린다")
        void notifiesNickname() {
            profileService.notifySignedUp("헬린이");

            verify(slackSignupNotifier).notify("헬린이");
        }
    }

    @Nested
    @DisplayName("프로필을 수정할 때")
    class UpdateProfile {

        private final Nickname newNickname = new Nickname("새닉네임");

        private UpdateUserProfileRequest updateRequest() {
            return new UpdateUserProfileRequest(
                    newNickname.getValue(),
                    "https://placehold.co/200x200?text=P2",
                    Gender.FEMALE,
                    LocalDate.of(2000, 1, 1),
                    new BigDecimal("180.0"),
                    WorkoutGoal.STRENGTH,
                    Level.ADVANCED);
        }

        @Test
        @DisplayName("다른 사람이 쓰는 닉네임이면 NICKNAME_DUPLICATED 예외가 발생하고 프로필은 그대로다")
        void duplicatedWhenNicknameUsedByOther() {
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            given(userProfileRepository.existsByNicknameAndUserIdNot(newNickname, loginUserId))
                    .willReturn(true);

            assertThatThrownBy(() -> profileService.updateProfile(loginUserId, updateRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
            assertThat(profile.getNickname()).isEqualTo(new Nickname(UserProfileFixture.nicknameOf(loginUserId)));
        }

        @Test
        @DisplayName("프로필이 없어도 다른 사람이 쓰는 닉네임이면 NICKNAME_DUPLICATED 예외가 발생한다")
        void duplicatedBeforeProfileNotFound() {
            given(userProfileRepository.existsByNicknameAndUserIdNot(newNickname, loginUserId))
                    .willReturn(true);

            assertThatThrownBy(() -> profileService.updateProfile(loginUserId, updateRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
        }

        @Test
        @DisplayName("조회한 프로필에 새 값이 적용되고 선점을 풀고 피드 작성자 캐시 무효화 이벤트를 발행한다")
        void appliesNewValuesToProfile() {
            // given
            UserProfile profile = UserProfileFixture.profile(loginUserId);
            given(userProfileRepository.findByUserId(loginUserId)).willReturn(Optional.of(profile));
            given(userProfileRepository.existsByNicknameAndUserIdNot(newNickname, loginUserId))
                    .willReturn(false);

            // when
            profileService.updateProfile(loginUserId, updateRequest());

            // then
            assertThat(profile.getNickname()).isEqualTo(newNickname);
            assertThat(profile.getProfileImageUrl().getValue()).isEqualTo("https://placehold.co/200x200?text=P2");
            assertThat(profile.getGender()).isEqualTo(Gender.FEMALE);
            assertThat(profile.getBirthDate()).isEqualTo(LocalDate.of(2000, 1, 1));
            assertThat(profile.getHeight()).isEqualByComparingTo("180.0");
            assertThat(profile.getWorkoutGoal()).isEqualTo(WorkoutGoal.STRENGTH);
            assertThat(profile.getLevel()).isEqualTo(Level.ADVANCED);
            verify(nicknameReservationRedisRepository).release(newNickname);
            verify(eventPublisher).publishEvent(new UserProfileChangedEvent(loginUserId));
        }
    }

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("체중·기피 부위·설정·프로필을 지우고 작성자 캐시 무효화 이벤트를 발행한다")
        void deletesUserDataAndPublishesChanged() {
            UUID userId = UUID.randomUUID();

            profileService.deleteAllOf(userId);

            verify(bodyWeightHistoryRepository).deleteAllByUserId(userId);
            verify(userAvoidedMuscleRepository).deleteAllByUserId(userId);
            verify(userSettingRepository).deleteByUserId(userId);
            verify(userProfileRepository).deleteByUserId(userId);
            verify(eventPublisher).publishEvent(new UserProfileChangedEvent(userId));
        }
    }
}
