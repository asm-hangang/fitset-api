package com.fitset.api.user.profile.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.user.profile.CreateProfileUseCase;
import com.fitset.api.user.profile.GetProfileUseCase;
import com.fitset.api.user.profile.UpdateProfileUseCase;
import com.fitset.api.user.profile.controller.dto.CreateUserProfileRequest;
import com.fitset.api.user.profile.controller.dto.UpdateUserProfileRequest;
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

    private final GetProfileUseCase getProfileUseCase;
    private final CreateProfileUseCase createProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/profile")
    public GetProfileUseCase.Output getProfile(@LoginUser UUID loginUserId) {
        return getProfileUseCase.execute(new GetProfileUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/users/me/profile")
    public CreateProfileUseCase.Output createProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        return createProfileUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/profile")
    public void updateProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        updateProfileUseCase.execute(request.toInput(loginUserId));
    }
}
