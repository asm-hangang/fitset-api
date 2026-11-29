package com.fitset.admin.report.controller;

import com.fitset.admin.report.service.AdminReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalReportController {

    private final AdminReportService adminReportService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/internal/v1/expired-reports")
    public void purgeExpiredReports() {
        adminReportService.purgeExpiredReports();
    }
}
