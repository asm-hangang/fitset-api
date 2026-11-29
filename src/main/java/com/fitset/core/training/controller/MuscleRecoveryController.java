package com.fitset.core.training.controller;

import com.fitset.core.training.dto.MuscleRecoveryListResponse;
import com.fitset.core.training.service.MuscleRecoveryService;
import com.fitset.global.security.web.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MuscleRecoveryController {

    private final MuscleRecoveryService muscleRecoveryService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/muscles/recovery")
    public MuscleRecoveryListResponse getMuscleRecoveries(@LoginUser UUID loginUserId) {
        return muscleRecoveryService.getMuscleRecoveries(loginUserId);
    }
}
