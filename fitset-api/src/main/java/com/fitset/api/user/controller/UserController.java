package com.fitset.api.user.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.user.controller.dto.CreateBodyWeightHistoryRequest;
import com.fitset.api.user.controller.dto.CreateUserProfileRequest;
import com.fitset.api.user.controller.dto.UpdateAvoidedMusclesRequest;
import com.fitset.api.user.controller.dto.UpdateUserProfileRequest;
import com.fitset.api.user.controller.dto.UpdateUserSettingRequest;
import com.fitset.api.user.usecase.CreateBodyWeightHistoryUseCase;
import com.fitset.api.user.usecase.CreateProfileUseCase;
import com.fitset.api.user.usecase.DeleteBodyWeightHistoryUseCase;
import com.fitset.api.user.usecase.GetAvoidedMusclesUseCase;
import com.fitset.api.user.usecase.GetBodyWeightHistoriesUseCase;
import com.fitset.api.user.usecase.GetProfileUseCase;
import com.fitset.api.user.usecase.GetSettingUseCase;
import com.fitset.api.user.usecase.UpdateAvoidedMusclesUseCase;
import com.fitset.api.user.usecase.UpdateProfileUseCase;
import com.fitset.api.user.usecase.UpdateSettingUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final GetProfileUseCase getProfileUseCase;
    private final CreateProfileUseCase createProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;
    private final CreateBodyWeightHistoryUseCase createBodyWeightHistoryUseCase;
    private final GetBodyWeightHistoriesUseCase getBodyWeightHistoriesUseCase;
    private final DeleteBodyWeightHistoryUseCase deleteBodyWeightHistoryUseCase;
    private final GetAvoidedMusclesUseCase getAvoidedMusclesUseCase;
    private final UpdateAvoidedMusclesUseCase updateAvoidedMusclesUseCase;
    private final GetSettingUseCase getSettingUseCase;
    private final UpdateSettingUseCase updateSettingUseCase;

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

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/body-weight-logs")
    public CreateBodyWeightHistoryUseCase.Output createBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateBodyWeightHistoryRequest request
    ) {
        return createBodyWeightHistoryUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/body-weight-logs")
    public GetBodyWeightHistoriesUseCase.Output getBodyWeightHistories(@LoginUser UUID loginUserId) {
        return getBodyWeightHistoriesUseCase.execute(new GetBodyWeightHistoriesUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/body-weight-logs/{bodyWeightHistoryId}")
    public void deleteBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @PathVariable UUID bodyWeightHistoryId
    ) {
        deleteBodyWeightHistoryUseCase.execute(new DeleteBodyWeightHistoryUseCase.Input(loginUserId, bodyWeightHistoryId));
    }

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
