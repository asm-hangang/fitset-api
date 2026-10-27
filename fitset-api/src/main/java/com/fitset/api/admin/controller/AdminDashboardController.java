package com.fitset.api.admin.controller;

import com.fitset.api.stats.usecase.AdminGetDashboardUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminGetDashboardUseCase adminGetDashboardUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/dashboard")
    public AdminGetDashboardUseCase.Output getDashboard() {
        return adminGetDashboardUseCase.execute();
    }
}
