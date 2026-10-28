package com.fitset.api.notification.push.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.notification.push.RegisterPushTokenUseCase;
import com.fitset.api.notification.push.controller.dto.RegisterPushTokenRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PushTokenController {

    private final RegisterPushTokenUseCase registerPushTokenUseCase;

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/push-tokens")
    public void registerPushToken(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody RegisterPushTokenRequest request
    ) {
        registerPushTokenUseCase.execute(request.toInput(loginUserId));
    }
}
