package com.fitset.admin.metrics.controller;

import com.fitset.admin.metrics.dto.AppMetricsResponse;
import com.fitset.admin.metrics.service.AdminAppMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminAppMetricsController {

    private final AdminAppMetricsService adminAppMetricsService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/metrics/app")
    public AppMetricsResponse getAppMetrics(@RequestParam(defaultValue = "30") int days) {
        return adminAppMetricsService.getAppMetrics(days);
    }
}
