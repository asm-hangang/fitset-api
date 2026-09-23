package com.fitset.notification.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.notification.dto.NotificationResponse;
import com.fitset.notification.dto.RegisterPushTokenRequest;
import com.fitset.notification.dto.UnreadNotificationCountResponse;
import com.fitset.notification.dto.UpdateNotificationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "알림", description = "푸시 토큰 등록·알림 목록·읽음 처리 API")
public interface NotificationApi {

    @Operation(
            summary = "푸시 토큰 등록",
            description = "이 기기의 FCM 토큰을 로그인 사용자에게 등록한다. 앱을 켤 때와 토큰이 바뀔 때마다 보낸다. 이미 등록된 토큰이면 그대로 두고, 다른 사용자에게 등록된 토큰이면 로그인 사용자로 옮긴다. 로그아웃하면 사용자의 토큰이 모두 지워진다. 본문 없이 204 로 답한다.")
    void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request);

    @Operation(
            summary = "알림 목록 조회",
            description = "내가 받은 응원(FEED_LIKE)·댓글(COMMENT)·댓글 좋아요(COMMENT_LIKE)·팔로우(FOLLOW) 알림을 최신순으로 조회한다. 문장은 type 으로 클라이언트가 만든다. feedTitle·commentContent 는 해당 없으면 null 이다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
    PaginationResponse<NotificationResponse> getNotifications(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "안 읽은 알림 개수", description = "홈 알림 뱃지에 쓸 안 읽은 알림 개수를 반환한다.")
    UnreadNotificationCountResponse getUnreadNotificationCount(UUID loginUserId);

    @Operation(summary = "알림 읽음", description = "알림 1건을 읽음으로 바꾼다. read 는 true 만 받는다. 본인 알림만. 본문 없이 204 로 답한다.")
    void updateNotification(
            UUID loginUserId,
            @Parameter(description = "알림 ID", required = true) UUID notificationId,
            UpdateNotificationRequest request
    );

    @Operation(summary = "알림 모두 읽음", description = "내 안 읽은 알림을 모두 읽음으로 바꾼다. read 는 true 만 받는다. 본문 없이 204 로 답한다.")
    void updateNotifications(UUID loginUserId, UpdateNotificationRequest request);
}
