package com.fitset.api;

import com.fitset.api.dto.AvoidedMuscleListResponse;
import com.fitset.api.dto.UpdateAvoidedMusclesRequest;
import com.fitset.api.dto.UpdateUserSettingRequest;
import com.fitset.api.dto.UserSettingResponse;
import com.fitset.domain.user.option.OptionService;
import com.fitset.global.security.LoginUser;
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

    private final OptionService optionService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/avoided-muscles")
    public AvoidedMuscleListResponse getAvoidedMuscles(@LoginUser UUID loginUserId) {
        return optionService.getAvoidedMuscles(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/avoided-muscles")
    public void updateAvoidedMuscles(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateAvoidedMusclesRequest request
    ) {
        optionService.updateAvoidedMuscles(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/settings")
    public UserSettingResponse getSetting(@LoginUser UUID loginUserId) {
        return optionService.getSetting(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/settings")
    public void updateSetting(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserSettingRequest request
    ) {
        optionService.updateSetting(loginUserId, request);
    }
}
