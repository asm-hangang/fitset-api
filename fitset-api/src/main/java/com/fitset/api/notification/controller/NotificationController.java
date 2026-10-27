package com.fitset.api.notification.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.notification.controller.dto.RegisterPushTokenRequest;
import com.fitset.api.notification.controller.dto.UpdateNotificationRequest;
import com.fitset.api.notification.usecase.GetNotificationsUseCase;
import com.fitset.api.notification.usecase.GetUnreadNotificationCountUseCase;
import com.fitset.api.notification.usecase.RegisterPushTokenUseCase;
import com.fitset.api.notification.usecase.UpdateNotificationUseCase;
import com.fitset.api.notification.usecase.UpdateNotificationsUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final RegisterPushTokenUseCase registerPushTokenUseCase;
    private final GetNotificationsUseCase getNotificationsUseCase;
    private final GetUnreadNotificationCountUseCase getUnreadNotificationCountUseCase;
    private final UpdateNotificationUseCase updateNotificationUseCase;
    private final UpdateNotificationsUseCase updateNotificationsUseCase;

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/push-tokens")
    public void registerPushToken(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody RegisterPushTokenRequest request
    ) {
        registerPushTokenUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications")
    public GetNotificationsUseCase.Output getNotifications(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getNotificationsUseCase.execute(new GetNotificationsUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications/unread-count")
    public GetUnreadNotificationCountUseCase.Output getUnreadNotificationCount(@LoginUser UUID loginUserId) {
        return getUnreadNotificationCountUseCase.execute(new GetUnreadNotificationCountUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications/{notificationId}")
    public void updateNotification(
            @LoginUser UUID loginUserId,
            @PathVariable UUID notificationId,
            @Valid @RequestBody UpdateNotificationRequest request
    ) {
        updateNotificationUseCase.execute(new UpdateNotificationUseCase.Input(loginUserId, notificationId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications")
    public void updateNotifications(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateNotificationRequest request
    ) {
        updateNotificationsUseCase.execute(new UpdateNotificationsUseCase.Input(loginUserId));
    }
}
