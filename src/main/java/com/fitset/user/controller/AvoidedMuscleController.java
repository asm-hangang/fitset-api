package com.fitset.user.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.service.MuscleService;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.user.service.UserAvoidedMuscleService;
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
public class AvoidedMuscleController implements AvoidedMuscleApi {

    private final UserAvoidedMuscleService userAvoidedMuscleService;
    private final MuscleService muscleService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/users/me/avoided-muscles", version = "1")
    public ListApiResponse<AvoidedMuscleResponse> getAvoidedMuscles(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(
                muscleService.getMuscles(userAvoidedMuscleService.getAvoidedMuscleIds(loginUserId)).stream()
                        .map(AvoidedMuscleResponse::from)
                        .toList());
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping(path = "/users/me/avoided-muscles", version = "1")
    public void updateAvoidedMuscles(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateAvoidedMusclesRequest request
    ) {
        userAvoidedMuscleService.updateAvoidedMuscles(loginUserId, request.distinctMuscleIds());
    }
}
