package com.fitset.core.notification.controller;

import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.dto.UpdateNotificationRequest;
import com.fitset.core.notification.facade.NotificationFacade;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.web.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationFacade notificationFacade;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications")
    public NotificationListResponse getNotifications(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return notificationFacade.getNotifications(loginUserId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/notifications/unread-count")
    public UnreadNotificationCountResponse getUnreadNotificationCount(@LoginUser UUID loginUserId) {
        return notificationFacade.getUnreadNotificationCount(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications/{notificationId}")
    public void updateNotification(
            @LoginUser UUID loginUserId,
            @PathVariable UUID notificationId,
            @Valid @RequestBody UpdateNotificationRequest request) {
        notificationFacade.readNotification(loginUserId, notificationId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/notifications")
    public void updateNotifications(
            @LoginUser UUID loginUserId, @Valid @RequestBody UpdateNotificationRequest request) {
        notificationFacade.readAllNotifications(loginUserId);
    }
}
