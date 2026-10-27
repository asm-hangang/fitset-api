package com.fitset.api.report.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.report.controller.dto.CreateReportRequest;
import com.fitset.api.report.usecase.CreateReportUseCase;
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

    private final CreateReportUseCase createReportUseCase;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/reports")
    public void createReport(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateReportRequest request
    ) {
        createReportUseCase.execute(request.toInput(loginUserId));
    }
}
