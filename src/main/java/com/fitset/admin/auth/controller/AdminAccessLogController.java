package com.fitset.admin.auth.controller;

import com.fitset.admin.auth.dto.AccessLogListResponse;
import com.fitset.admin.auth.service.AdminAccessLogService;
import com.fitset.global.common.PageQuery;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminAccessLogController {

    private final AdminAccessLogService adminAccessLogService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/access-logs")
    public AccessLogListResponse getAccessLogs(
            @RequestParam @Nullable UUID adminId,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return adminAccessLogService.getAccessLogs(adminId, from, to, PageQuery.of(page, limit));
    }
}
