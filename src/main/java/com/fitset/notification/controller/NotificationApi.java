package com.fitset.notification.controller;

import com.fitset.notification.dto.RegisterPushTokenRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "알림", description = "푸시 토큰 등록 API")
public interface NotificationApi {

    @Operation(
            summary = "푸시 토큰 등록",
            description = "이 기기의 FCM 토큰을 로그인 사용자에게 등록한다. 앱을 켤 때와 토큰이 바뀔 때마다 보낸다. 이미 등록된 토큰이면 그대로 두고, 다른 사용자에게 등록된 토큰이면 로그인 사용자로 옮긴다. 로그아웃하면 사용자의 토큰이 모두 지워진다. 본문 없이 204 로 답한다.")
    void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request);
}
