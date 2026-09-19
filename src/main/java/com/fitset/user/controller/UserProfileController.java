package com.fitset.user.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.CreateUserProfileResponse;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.service.UserProfileService;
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
public class UserProfileController implements UserProfileApi {

    private final UserProfileService userProfileService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/users/me/profile", version = "1")
    public UserProfileResponse getProfile(@LoginUser UUID loginUserId) {
        return UserProfileResponse.from(userProfileService.getProfile(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(path = "/users/me/profile", version = "1")
    public CreateUserProfileResponse createProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        return new CreateUserProfileResponse(
                userProfileService.createProfile(request.toNewUserProfile(loginUserId)));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(path = "/users/me/profile", version = "1")
    public void updateProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        userProfileService.updateProfile(loginUserId, request.toNewUserProfile(loginUserId));
    }
}
