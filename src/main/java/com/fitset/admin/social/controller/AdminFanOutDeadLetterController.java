package com.fitset.admin.social.controller;

import com.fitset.admin.social.dto.FanOutDeadLetterListResponse;
import com.fitset.admin.social.service.AdminFanOutDeadLetterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminFanOutDeadLetterController {

    private final AdminFanOutDeadLetterService adminFanOutDeadLetterService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/fan-out-dead-letters")
    public FanOutDeadLetterListResponse getFanOutDeadLetters() {
        return adminFanOutDeadLetterService.getFanOutDeadLetters();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/admin/fan-out-dead-letter-redrives")
    public void redriveFanOutDeadLetters() {
        adminFanOutDeadLetterService.redriveFanOutDeadLetters();
    }
}
