package com.fitset.core.auth.controller;

import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.service.TestLoginService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("dev")
@RestController
@RequiredArgsConstructor
public class TestLoginController {

    private final TestLoginService testLoginService;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/test-login")
    public TokenResponse login(@RequestHeader(name = "X-Test-Login-Key", required = false) @Nullable String key) {
        return testLoginService.login(key);
    }
}
