package com.fitset.api.recovery.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.recovery.usecase.GetMuscleRecoveriesUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MuscleRecoveryController {

    private final GetMuscleRecoveriesUseCase getMuscleRecoveriesUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/muscles/recovery")
    public GetMuscleRecoveriesUseCase.Output getMuscleRecoveries(@LoginUser UUID loginUserId) {
        return getMuscleRecoveriesUseCase.execute(new GetMuscleRecoveriesUseCase.Input(loginUserId));
    }
}
