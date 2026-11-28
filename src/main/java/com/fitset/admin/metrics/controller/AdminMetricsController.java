package com.fitset.admin.metrics.controller;

import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.admin.metrics.service.AdminMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminMetricsController {

    private final AdminMetricsService adminMetricsService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/metrics/workouts")
    public WorkoutMetricsResponse getWorkoutMetrics(@RequestParam(defaultValue = "30") int days) {
        return adminMetricsService.getWorkoutMetrics(days);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/metrics/users")
    public UserMetricsResponse getUserMetrics(@RequestParam(defaultValue = "30") int days) {
        return adminMetricsService.getUserMetrics(days);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/metrics/social")
    public SocialMetricsResponse getSocialMetrics(@RequestParam(defaultValue = "30") int days) {
        return adminMetricsService.getSocialMetrics(days);
    }
}
