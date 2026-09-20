package com.fitset.stats.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.stats.dto.WorkoutStatsResponse;
import com.fitset.stats.service.WorkoutStatsService;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WorkoutStatsController implements WorkoutStatsApi {

    private final WorkoutStatsService workoutStatsService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/stats", version = "1")
    public WorkoutStatsResponse getWorkoutStats(
            @LoginUser UUID loginUserId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        return workoutStatsService.getWorkoutStats(loginUserId, from, to);
    }
}
