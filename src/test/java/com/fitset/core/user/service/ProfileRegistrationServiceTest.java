package com.fitset.core.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("프로필 서비스")
class ProfileRegistrationServiceTest {

    @Mock
    ProfileService profileService;

    @Mock
    NicknameReservationService nicknameReservationService;

    @InjectMocks
    ProfileRegistrationService profileRegistrationService;

    private final UUID loginUserId = UUID.randomUUID();
    private final Nickname nickname = new Nickname(UserProfileFixture.NICKNAME);

    @Nested
    @DisplayName("닉네임 사용 가능 여부를 확인할 때")
    class GetNicknameAvailability {

        @Test
        @DisplayName("다른 사람이 프로필에 쓰는 닉네임이면 사용 불가이고 선점하지 않는다")
        void unavailableWhenUsedByOther() {
            given(profileService.nicknameOwnership(nickname)).willReturn(new NicknameOccupancy(UUID.randomUUID()));

            NicknameAvailabilityResponse response =
                    profileRegistrationService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isFalse();
            verify(nicknameReservationService, never()).reserve(any(), any());
        }

        @Test
        @DisplayName("다른 사람이 선점한 닉네임이면 사용 불가이고 선점하지 않는다")
        void unavailableWhenReservedByOther() {
            given(profileService.nicknameOwnership(nickname)).willReturn(new NicknameOccupancy(null));
            given(nicknameReservationService.reservationOf(nickname))
                    .willReturn(new NicknameOccupancy(UUID.randomUUID()));

            NicknameAvailabilityResponse response =
                    profileRegistrationService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isFalse();
            verify(nicknameReservationService, never()).reserve(any(), any());
        }

        @Test
        @DisplayName("아무도 쓰지 않으면 사용 가능이고 로그인 사용자 몫으로 선점한다")
        void availableAndReservedWhenFree() {
            given(profileService.nicknameOwnership(nickname)).willReturn(new NicknameOccupancy(null));
            given(nicknameReservationService.reservationOf(nickname)).willReturn(new NicknameOccupancy(null));

            NicknameAvailabilityResponse response =
                    profileRegistrationService.getNicknameAvailability(loginUserId, UserProfileFixture.NICKNAME);

            assertThat(response.available()).isTrue();
            verify(nicknameReservationService).reserve(nickname, loginUserId);
        }
    }

    @Nested
    @DisplayName("프로필을 만들 때")
    class CreateProfile {

        private CreateUserProfileRequest createRequest() {
            return new CreateUserProfileRequest(
                    UserProfileFixture.NICKNAME,
                    UserProfileFixture.PROFILE_IMAGE_URL,
                    Gender.MALE,
                    UserProfileFixture.BIRTH_DATE,
                    UserProfileFixture.HEIGHT,
                    new BigDecimal("72.50"),
                    WorkoutGoal.HYPERTROPHY,
                    Level.INTERMEDIATE);
        }

        @Test
        @DisplayName("다른 사람이 선점한 닉네임이면 NICKNAME_DUPLICATED 예외가 발생하고 저장하지 않는다")
        void duplicatedWhenReservedByOther() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED))
                    .given(nicknameReservationService)
                    .verifyNotReservedByOther(nickname, loginUserId);

            assertThatThrownBy(() -> profileRegistrationService.createProfile(loginUserId, createRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
            verify(profileService, never()).createProfile(any(), any());
            verify(nicknameReservationService, never()).release(any());
        }

        @Test
        @DisplayName("프로필을 저장한 뒤에 닉네임 선점을 푼다")
        void createsThenReleasesReservation() {
            UUID profileId = UUID.randomUUID();
            CreateUserProfileRequest request = createRequest();
            given(profileService.createProfile(loginUserId, request))
                    .willReturn(new CreateUserProfileResponse(profileId));

            CreateUserProfileResponse response = profileRegistrationService.createProfile(loginUserId, request);

            assertThat(response.profileId()).isEqualTo(profileId);
            InOrder order = inOrder(nicknameReservationService, profileService);
            order.verify(nicknameReservationService).verifyNotReservedByOther(nickname, loginUserId);
            order.verify(profileService).createProfile(loginUserId, request);
            order.verify(nicknameReservationService).release(nickname);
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
        @DisplayName("다른 사람이 선점한 닉네임이면 NICKNAME_DUPLICATED 예외가 발생하고 수정하지 않는다")
        void duplicatedWhenReservedByOther() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED))
                    .given(nicknameReservationService)
                    .verifyNotReservedByOther(newNickname, loginUserId);

            assertThatThrownBy(() -> profileRegistrationService.updateProfile(loginUserId, updateRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
            verify(profileService, never()).updateProfile(any(), any());
            verify(nicknameReservationService, never()).release(any());
        }

        @Test
        @DisplayName("프로필을 수정한 뒤에 닉네임 선점을 푼다")
        void updatesThenReleasesReservation() {
            UpdateUserProfileRequest request = updateRequest();

            profileRegistrationService.updateProfile(loginUserId, request);

            InOrder order = inOrder(nicknameReservationService, profileService);
            order.verify(nicknameReservationService).verifyNotReservedByOther(newNickname, loginUserId);
            order.verify(profileService).updateProfile(loginUserId, request);
            order.verify(nicknameReservationService).release(newNickname);
        }
    }
}
