package com.fitset.notification.controller;

import com.fitset._config.LoginUser;
import com.fitset.notification.dto.RegisterPushTokenRequest;
import com.fitset.notification.service.PushTokenService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NotificationController implements NotificationApi {

    private final PushTokenService pushTokenService;

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/push-tokens")
    public void registerPushToken(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody RegisterPushTokenRequest request
    ) {
        pushTokenService.registerPushToken(loginUserId, request);
    }
}
