package com.fitset.api;

import com.fitset.api.dto.LoginRequest;
import com.fitset.api.dto.LoginResponse;
import com.fitset.api.dto.TokenRefreshRequest;
import com.fitset.api.dto.TokenResponse;
import com.fitset.domain.auth.account.LoginService;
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
public class AuthController {

    private final LoginService loginService;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.login(request);
    }

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/token/refresh")
    public TokenResponse refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return loginService.refresh(request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/auth/logout")
    public void logout(@LoginUser UUID loginUserId) {
        loginService.logout(loginUserId);
    }
}
