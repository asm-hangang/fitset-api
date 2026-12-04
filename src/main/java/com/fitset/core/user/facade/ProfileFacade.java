package com.fitset.core.user.facade;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.core.user.service.NicknameReservationService;
import com.fitset.core.user.service.ProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfileFacade {

    private final ProfileService profileService;
    private final NicknameReservationService nicknameReservationService;

    public UserProfileResponse getProfile(UUID loginUserId) {
        return profileService.getProfile(loginUserId);
    }

    public NicknameAvailabilityResponse getNicknameAvailability(UUID loginUserId, String nickname) {
        Nickname candidate = new Nickname(nickname);
        boolean taken = profileService.isNicknameTakenByOther(candidate, loginUserId)
                || nicknameReservationService.isReservedByOther(candidate, loginUserId);
        if (taken) {
            return NicknameAvailabilityResponse.of(false);
        }

        nicknameReservationService.reserve(candidate, loginUserId);

        return NicknameAvailabilityResponse.of(true);
    }

    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        nicknameReservationService.verifyNotReservedByOther(nickname, loginUserId);

        CreateUserProfileResponse response = profileService.createProfile(loginUserId, request);
        nicknameReservationService.release(nickname);

        return response;
    }

    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        nicknameReservationService.verifyNotReservedByOther(nickname, loginUserId);

        profileService.updateProfile(loginUserId, request);
        nicknameReservationService.release(nickname);
    }
}
