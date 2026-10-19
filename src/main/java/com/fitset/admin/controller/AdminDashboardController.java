package com.fitset.admin.controller;

import com.fitset.admin.dto.AdminDashboardResponse;
import com.fitset.stats.service.ServiceMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ServiceMetricsService serviceMetricsService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/dashboard")
    public AdminDashboardResponse getDashboard() {
        return serviceMetricsService.getDashboard();
    }
}
