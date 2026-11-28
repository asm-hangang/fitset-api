package com.fitset.core.auth.controller;

import com.fitset.core.auth.dto.TokenRefreshRequest;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.service.TokenService;
import com.fitset.global.security.web.LoginUser;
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
public class TokenController {

    private final TokenService tokenService;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/token/refresh")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return tokenService.refresh(request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/auth/logout")
    public void logout(@LoginUser UUID loginUserId) {
        tokenService.logout(loginUserId);
    }
}
