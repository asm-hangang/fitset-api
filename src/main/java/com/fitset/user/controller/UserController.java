package com.fitset.user.controller;

import com.fitset._config.LoginUser;
import com.fitset._common.dto.ListApiResponse;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.dto.FavoriteExerciseResponse;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.CreateUserProfileResponse;
import com.fitset.user.dto.UpdateUserProfileRequest;
import com.fitset.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.user.dto.UpdateUserSettingRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.dto.UserSettingResponse;
import com.fitset.user.service.BodyWeightHistoryService;
import com.fitset.user.service.UserAvoidedMuscleService;
import com.fitset.user.service.UserFavoriteExerciseService;
import com.fitset.user.service.UserProfileService;
import com.fitset.user.service.UserSettingService;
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
public class UserController implements UserApi {

    private final UserProfileService userProfileService;
    private final BodyWeightHistoryService bodyWeightHistoryService;
    private final UserAvoidedMuscleService userAvoidedMuscleService;
    private final UserFavoriteExerciseService userFavoriteExerciseService;
    private final UserSettingService userSettingService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/profile")
    public UserProfileResponse getProfile(@LoginUser UUID loginUserId) {
        return userProfileService.getProfile(loginUserId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/users/me/profile")
    public CreateUserProfileResponse createProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateUserProfileRequest request
    ) {
        return new CreateUserProfileResponse(userProfileService.createProfile(loginUserId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/profile")
    public void updateProfile(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        userProfileService.updateProfile(loginUserId, request);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/body-weight-logs")
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateBodyWeightHistoryRequest request
    ) {
        return new CreateBodyWeightHistoryResponse(
                bodyWeightHistoryService.createBodyWeightHistory(loginUserId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/body-weight-logs")
    public ListApiResponse<BodyWeightHistoryResponse> getBodyWeightHistories(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(bodyWeightHistoryService.getBodyWeightHistories(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/body-weight-logs/{bodyWeightHistoryId}")
    public void deleteBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @PathVariable UUID bodyWeightHistoryId
    ) {
        bodyWeightHistoryService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/favorite-exercises")
    public ListApiResponse<FavoriteExerciseResponse> getFavoriteExercises(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(userFavoriteExerciseService.getFavoriteExercises(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/favorite-exercises/{exerciseId}")
    public void addFavoriteExercise(
            @LoginUser UUID loginUserId,
            @PathVariable UUID exerciseId
    ) {
        userFavoriteExerciseService.addFavoriteExercise(loginUserId, exerciseId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me/favorite-exercises/{exerciseId}")
    public void removeFavoriteExercise(
            @LoginUser UUID loginUserId,
            @PathVariable UUID exerciseId
    ) {
        userFavoriteExerciseService.removeFavoriteExercise(loginUserId, exerciseId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/avoided-muscles")
    public ListApiResponse<AvoidedMuscleResponse> getAvoidedMuscles(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(userAvoidedMuscleService.getAvoidedMuscles(loginUserId));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/avoided-muscles")
    public void updateAvoidedMuscles(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateAvoidedMusclesRequest request
    ) {
        userAvoidedMuscleService.updateAvoidedMuscles(loginUserId, request.distinctMuscleIds());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/settings")
    public UserSettingResponse getSetting(@LoginUser UUID loginUserId) {
        return userSettingService.getSetting(loginUserId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/settings")
    public void updateSetting(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateUserSettingRequest request
    ) {
        userSettingService.updateSetting(loginUserId, request);
    }
}
