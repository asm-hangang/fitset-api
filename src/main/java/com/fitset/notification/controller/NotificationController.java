package com.fitset.notification.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset._config.LoginUser;
import com.fitset.notification.dto.NotificationResponse;
import com.fitset.notification.dto.RegisterPushTokenRequest;
import com.fitset.notification.dto.UnreadNotificationCountResponse;
import com.fitset.notification.dto.UpdateNotificationRequest;
import com.fitset.notification.service.NotificationService;
import com.fitset.notification.service.PushTokenService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
public class NotificationController implements NotificationApi {

    private final PushTokenService pushTokenService;
    private final NotificationService notificationService;

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/push-tokens")
    public void registerPushToken(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody RegisterPushTokenRequest request
    ) {
        pushTokenService.registerPushToken(loginUserId, request);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications")
    public PaginationResponse<NotificationResponse> getNotifications(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return notificationService.getNotifications(loginUserId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications/unread-count")
    public UnreadNotificationCountResponse getUnreadNotificationCount(@LoginUser UUID loginUserId) {
        return notificationService.getUnreadNotificationCount(loginUserId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications/{notificationId}")
    public void updateNotification(
            @LoginUser UUID loginUserId,
            @PathVariable UUID notificationId,
            @Valid @RequestBody UpdateNotificationRequest request
    ) {
        notificationService.updateNotification(loginUserId, notificationId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications")
    public void updateNotifications(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody UpdateNotificationRequest request
    ) {
        notificationService.updateNotifications(loginUserId);
    }
}
