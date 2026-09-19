package com.fitset.stats.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.exercise.service.MuscleService;
import com.fitset.stats.domain.WorkoutStats;
import com.fitset.stats.dto.WorkoutStatsResponse;
import com.fitset.stats.service.WorkoutStatsService;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WorkoutStatsController implements WorkoutStatsApi {

    private final WorkoutStatsService workoutStatsService;
    private final MuscleService muscleService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/workouts/stats", version = "1")
    public WorkoutStatsResponse getWorkoutStats(
            @LoginUser UUID loginUserId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        WorkoutStats stats = workoutStatsService.getWorkoutStats(loginUserId, from, to);

        return WorkoutStatsResponse.of(stats, muscleService.getMuscles(stats.muscleIds()));
    }
}
