package com.fitset.core.notification.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.patch;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.core.notification.domain.NotificationType;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("알림 API 문서")
class NotificationApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "알림";
    private static final UUID NOTIFICATION_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID ACTOR_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");
    private static final UUID WORKOUT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000801");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000701");

    private static final String READ_BODY = """
            {
              "read": true
            }""";

    @Test
    @DisplayName("알림 목록 조회")
    void getNotifications() throws Exception {
        given(notificationService.getNotifications(LOGIN_USER_ID, PageQuery.of(0, 20)))
                .willReturn(new NotificationListResponse(
                        List.of(new NotificationListResponse.NotificationResponse(
                                NOTIFICATION_ID,
                                NotificationType.COMMENT,
                                new NotificationListResponse.ActorResponse(
                                        ACTOR_ID, "철수", "https://t1.kakaocdn.net/account_images/chulsoo.jpg"),
                                FEED_ID,
                                WORKOUT_ID,
                                "오늘 가슴 운동",
                                COMMENT_ID,
                                "벤치 무게 많이 늘었네요!",
                                false,
                                Instant.parse("2026-09-27T09:00:00Z"))),
                        false));

        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "notification-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("알림 목록 조회")
                                .description(
                                        "내가 받은 응원(FEED_LIKE)·댓글(COMMENT)·댓글 좋아요(COMMENT_LIKE)·팔로우(FOLLOW) 알림을 최신순으로 조회한다. 문장은 type 으로 클라이언트가 만든다. feedTitle·commentContent 는 해당 없으면 null 이다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
                                .queryParameters(
                                        parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수 (1~100). 기본 20")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("알림 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("알림 ID"),
                                        fieldWithPath("items[].type")
                                                .type(STRING)
                                                .description("알림 종류 (FEED_LIKE·COMMENT·COMMENT_LIKE·FOLLOW)"),
                                        fieldWithPath("items[].actor")
                                                .type(OBJECT)
                                                .description("알림을 일으킨 사용자"),
                                        fieldWithPath("items[].actor.userId")
                                                .type(STRING)
                                                .description("사용자 ID"),
                                        fieldWithPath("items[].actor.nickname")
                                                .type(STRING)
                                                .description("닉네임"),
                                        fieldWithPath("items[].actor.profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL"),
                                        fieldWithPath("items[].feedId")
                                                .type(STRING)
                                                .description("관련 피드 ID. FOLLOW 면 null")
                                                .optional(),
                                        fieldWithPath("items[].workoutId")
                                                .type(STRING)
                                                .description(
                                                        "관련 피드의 운동 기록 ID. 눌렀을 때 운동 기록 상세(GET /api/v1/workouts/{workoutId})로 이동. FOLLOW 면 null")
                                                .optional(),
                                        fieldWithPath("items[].feedTitle")
                                                .type(STRING)
                                                .description("관련 피드 제목. 해당 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].commentId")
                                                .type(STRING)
                                                .description("관련 댓글 ID. COMMENT·COMMENT_LIKE 가 아니면 null")
                                                .optional(),
                                        fieldWithPath("items[].commentContent")
                                                .type(STRING)
                                                .description("관련 댓글 내용. 해당 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].read")
                                                .type(BOOLEAN)
                                                .description("읽음 여부"),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("알림 생성 시각"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                                .build()));
    }

    @Test
    @DisplayName("안 읽은 알림 개수 조회")
    void getUnreadNotificationCount() throws Exception {
        given(notificationService.getUnreadNotificationCount(LOGIN_USER_ID))
                .willReturn(new UnreadNotificationCountResponse(3));

        mockMvc.perform(get("/api/v1/notifications/unread-count").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "notification-unread-count",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("안 읽은 알림 개수")
                                .description("홈 알림 뱃지에 쓸 안 읽은 알림 개수를 반환한다.")
                                .responseFields(
                                        fieldWithPath("count").type(NUMBER).description("안 읽은 알림 개수"))
                                .build()));
    }

    @Test
    @DisplayName("알림 읽음")
    void updateNotification() throws Exception {
        mockMvc.perform(patch("/api/v1/notifications/{notificationId}", NOTIFICATION_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(READ_BODY))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "notification-read",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("알림 읽음")
                                .description("알림 1건을 읽음으로 바꾼다. read 는 true 만 받는다. 본인 알림만. 본문 없이 204 로 답한다.")
                                .pathParameters(
                                        parameterWithName("notificationId").description("알림 ID"))
                                .requestFields(
                                        fieldWithPath("read").type(BOOLEAN).description("읽음 여부. 필수, true 만 허용"))
                                .build()));
    }

    @Test
    @DisplayName("알림 모두 읽음")
    void updateNotifications() throws Exception {
        mockMvc.perform(patch("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(READ_BODY))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "notification-read-all",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("알림 모두 읽음")
                                .description("내 안 읽은 알림을 모두 읽음으로 바꾼다. read 는 true 만 받는다. 본문 없이 204 로 답한다.")
                                .requestFields(
                                        fieldWithPath("read").type(BOOLEAN).description("읽음 여부. 필수, true 만 허용"))
                                .build()));
    }
}
