package com.fitset.auth.controller;

import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.service.TestLoginService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("dev")
@RestController
@RequiredArgsConstructor
public class TestLoginController implements TestLoginApi {

    private final TestLoginService testLoginService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/test-login")
    public TokenResponse login() {
        return TokenResponse.from(testLoginService.login());
    }
}
