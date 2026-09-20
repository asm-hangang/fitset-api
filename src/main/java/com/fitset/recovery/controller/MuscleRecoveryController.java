package com.fitset.recovery.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.service.MuscleService;
import com.fitset.recovery.domain.MuscleRecovery;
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
    private final MuscleService muscleService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/muscles/recovery", version = "1")
    public ListApiResponse<MuscleRecoveryResponse> getMuscleRecoveries(@LoginUser UUID loginUserId) {
        List<MuscleRecovery> recoveries = muscleRecoveryService.getMuscleRecoveries(loginUserId);

        return ListApiResponse.of(MuscleRecoveryResponse.ofAll(recoveries, muscleService.getMuscles()));
    }
}
