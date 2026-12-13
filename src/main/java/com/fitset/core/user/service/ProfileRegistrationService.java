package com.fitset.core.user.service;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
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

    public NicknameAvailabilityResponse checkAndReserveNickname(UUID loginUserId, String nickname) {
        Nickname candidate = new Nickname(nickname);
        NicknameOccupancy ownership = profileService.nicknameOwnership(candidate);

        if (!ownership.isAvailableTo(loginUserId)) {
            return NicknameAvailabilityResponse.of(false);
        }

        boolean reserved = nicknameReservationService.tryReserve(candidate, loginUserId);
        return NicknameAvailabilityResponse.of(reserved);
    }

    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        nicknameReservationService.verifyNotReservedByOther(nickname, loginUserId);

        CreateUserProfileResponse response = profileService.createProfile(loginUserId, request);
        nicknameReservationService.release(nickname, loginUserId);

        return response;
    }

    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        nicknameReservationService.verifyNotReservedByOther(nickname, loginUserId);

        profileService.updateProfile(loginUserId, request);
        nicknameReservationService.release(nickname, loginUserId);
    }
}
