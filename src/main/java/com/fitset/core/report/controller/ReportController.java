package com.fitset.core.report.controller;

import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.service.ReportService;
import com.fitset.global.security.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/reports")
    public void createReport(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateReportRequest request
    ) {
        reportService.createReport(loginUserId, request);
    }
}
