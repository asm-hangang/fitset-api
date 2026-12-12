package com.fitset.core.user.controller;

import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.core.user.service.ProfileRegistrationService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.security.web.LoginUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final ProfileRegistrationService profileRegistrationService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/profile")
    public UserProfileResponse getProfile(@LoginUser UUID loginUserId) {
        return profileService.getProfile(loginUserId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/nickname-availability")
    public NicknameAvailabilityResponse getNicknameAvailability(
            @LoginUser UUID loginUserId, @RequestParam @NotBlank String nickname) {
        return profileRegistrationService.getNicknameAvailability(loginUserId, nickname);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/users/me/profile")
    public CreateUserProfileResponse createProfile(
            @LoginUser UUID loginUserId, @Valid @RequestBody CreateUserProfileRequest request) {
        return profileRegistrationService.createProfile(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/profile")
    public void updateProfile(@LoginUser UUID loginUserId, @Valid @RequestBody UpdateUserProfileRequest request) {
        profileRegistrationService.updateProfile(loginUserId, request);
    }
}
