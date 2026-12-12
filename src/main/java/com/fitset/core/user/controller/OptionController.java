package com.fitset.core.user.controller;

import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.core.user.dto.UpdateUserSettingRequest;
import com.fitset.core.user.dto.UserSettingResponse;
import com.fitset.core.user.service.UserPreferenceService;
import com.fitset.global.security.web.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class OptionController {

    private final UserPreferenceService userPreferenceService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/avoided-muscles")
    public AvoidedMuscleListResponse getAvoidedMuscles(@LoginUser UUID loginUserId) {
        return userPreferenceService.getAvoidedMuscles(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/avoided-muscles")
    public void updateAvoidedMuscles(
            @LoginUser UUID loginUserId, @Valid @RequestBody UpdateAvoidedMusclesRequest request) {
        userPreferenceService.updateAvoidedMuscles(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/settings")
    public UserSettingResponse getSetting(@LoginUser UUID loginUserId) {
        return userPreferenceService.getSetting(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/settings")
    public void updateSetting(@LoginUser UUID loginUserId, @Valid @RequestBody UpdateUserSettingRequest request) {
        userPreferenceService.updateSetting(loginUserId, request);
    }
}
