package com.fitset.auth.controller;

import com.fitset._config.LoginUser;
import com.fitset.auth.controller.dto.LoginRequest;
import com.fitset.auth.controller.dto.TokenRefreshRequest;
import com.fitset.auth.usecase.LoginUseCase;
import com.fitset.auth.usecase.LogoutUseCase;
import com.fitset.auth.usecase.RefreshTokenUseCase;
import com.fitset.auth.usecase.WithdrawUseCase;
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
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final WithdrawUseCase withdrawUseCase;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/login")
    public LoginUseCase.Output login(@Valid @RequestBody LoginRequest request) {
        return loginUseCase.execute(request.toInput());
    }

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/auth/token/refresh")
    public RefreshTokenUseCase.Output refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return refreshTokenUseCase.execute(request.toInput());
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/auth/logout")
    public void logout(@LoginUser UUID loginUserId) {
        logoutUseCase.execute(new LogoutUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me")
    public void withdraw(@LoginUser UUID loginUserId) {
        withdrawUseCase.execute(new WithdrawUseCase.Input(loginUserId));
    }
}
