package com.fitset.admin.metrics.controller;

import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.admin.metrics.service.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/dashboard")
    public DashboardResponse getDashboard() {
        return adminDashboardService.getDashboard();
    }
}
