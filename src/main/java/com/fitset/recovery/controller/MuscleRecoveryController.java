package com.fitset.recovery.controller;

import com.fitset._config.LoginUser;
import com.fitset.dto.ListApiResponse;
import com.fitset.recovery.dto.MuscleRecoveryResponse;
import com.fitset.recovery.service.MuscleRecoveryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MuscleRecoveryController implements MuscleRecoveryApi {

    private final MuscleRecoveryService muscleRecoveryService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/muscles/recovery")
    public ListApiResponse<MuscleRecoveryResponse> getMuscleRecoveries(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(muscleRecoveryService.getMuscleRecoveries(loginUserId));
    }
}
