package com.fitset.auth.controller;

import com.fitset._config.LoginUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.service.AuthService;
import com.fitset.auth.service.TestLoginService;
import com.fitset.auth.service.WithdrawalService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController implements AuthApi {

    private final AuthService authService;
    private final WithdrawalService withdrawalService;
    private final TestLoginService testLoginService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginResponse.of(authService.login(request));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/test-login")
    public TokenResponse testLogin() {
        return TokenResponse.from(testLoginService.login());
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/token/refresh")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return TokenResponse.from(authService.refresh(request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/auth/logout")
    public void logout(@LoginUser UUID loginUserId) {
        authService.logout(loginUserId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me")
    public void withdraw(@LoginUser UUID loginUserId) {
        withdrawalService.withdraw(loginUserId);
    }
}
