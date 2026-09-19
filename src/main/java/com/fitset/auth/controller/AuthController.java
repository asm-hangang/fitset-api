package com.fitset.auth.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.service.AuthService;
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
public class AuthController implements AuthApi {

    private final AuthService authService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping(path = "/auth/login", version = "1")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginResponse.of(authService.login(request));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping(path = "/auth/token/refresh", version = "1")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return TokenResponse.from(authService.refresh(request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping(path = "/auth/logout", version = "1")
    public void logout(@LoginUser UUID loginUserId) {
        authService.logout(loginUserId);
    }
}
