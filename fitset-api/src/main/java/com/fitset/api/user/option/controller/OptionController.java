package com.fitset.api.user.option.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.user.option.GetAvoidedMusclesUseCase;
import com.fitset.api.user.option.GetSettingUseCase;
import com.fitset.api.user.option.UpdateAvoidedMusclesUseCase;
import com.fitset.api.user.option.UpdateSettingUseCase;
import com.fitset.api.user.option.controller.dto.UpdateAvoidedMusclesRequest;
import com.fitset.api.user.option.controller.dto.UpdateUserSettingRequest;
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

    private final GetAvoidedMusclesUseCase getAvoidedMusclesUseCase;
    private final UpdateAvoidedMusclesUseCase updateAvoidedMusclesUseCase;
    private final GetSettingUseCase getSettingUseCase;
    private final UpdateSettingUseCase updateSettingUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/avoided-muscles")
    public GetAvoidedMusclesUseCase.Output getAvoidedMuscles(@LoginUser UUID loginUserId) {
        return getAvoidedMusclesUseCase.execute(new GetAvoidedMusclesUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/avoided-muscles")
    public void updateAvoidedMuscles(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateAvoidedMusclesRequest request
    ) {
        updateAvoidedMusclesUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/settings")
    public GetSettingUseCase.Output getSetting(@LoginUser UUID loginUserId) {
        return getSettingUseCase.execute(new GetSettingUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/settings")
    public void updateSetting(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserSettingRequest request
    ) {
        updateSettingUseCase.execute(request.toInput(loginUserId));
    }
}
