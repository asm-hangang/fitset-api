package com.fitset.core.user.service;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProfileRegistrationService {

    private final ProfileService profileService;
    private final NicknameReservationService nicknameReservationService;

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
