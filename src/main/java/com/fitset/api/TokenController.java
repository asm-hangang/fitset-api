package com.fitset.api;

import com.fitset.api.dto.TokenRefreshRequest;
import com.fitset.api.dto.TokenResponse;
import com.fitset.domain.auth.token.TokenService;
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
