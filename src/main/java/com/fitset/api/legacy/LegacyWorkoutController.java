package com.fitset.api.legacy;

import com.fitset.domain.social.feed.detail.legacy.LegacyWorkoutDetailService;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LegacyWorkoutController {

    private final LegacyWorkoutDetailService legacyWorkoutDetailService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/workouts/{workoutId}")
    public LegacyWorkoutDetailResponse getWorkout(
            @LoginUser UUID loginUserId,
            @PathVariable UUID workoutId
    ) {
        return legacyWorkoutDetailService.getWorkout(loginUserId, workoutId);
    }
}
