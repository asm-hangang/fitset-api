package com.fitset.core.notification.controller;

import com.fitset.core.notification.dto.RegisterPushTokenRequest;
import com.fitset.core.notification.service.PushService;
import com.fitset.global.security.LoginUser;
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

    private final PushService pushService;

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/push-tokens")
    public void registerPushToken(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody RegisterPushTokenRequest request
    ) {
        pushService.registerPushToken(loginUserId, request);
    }
}
