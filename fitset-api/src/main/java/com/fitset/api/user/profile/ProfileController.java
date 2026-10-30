package com.fitset.api.user.profile;

import com.fitset.api.config.LoginUser;
import com.fitset.api.user.profile.dto.CreateUserProfileRequest;
import com.fitset.api.user.profile.dto.CreateUserProfileResponse;
import com.fitset.api.user.profile.dto.UpdateUserProfileRequest;
import com.fitset.api.user.profile.dto.UserProfileResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/profile")
    public UserProfileResponse getProfile(@LoginUser UUID loginUserId) {
        return profileService.getProfile(loginUserId);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/users/me/profile")
    public CreateUserProfileResponse createProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        return profileService.createProfile(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/profile")
    public void updateProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        profileService.updateProfile(loginUserId, request);
    }
}
