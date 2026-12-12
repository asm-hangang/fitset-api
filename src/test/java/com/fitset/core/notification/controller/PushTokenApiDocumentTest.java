package com.fitset.core.notification.controller;

import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("푸시 토큰 API 문서")
class PushTokenApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "알림";

    @Test
    @DisplayName("푸시 토큰 등록")
    void registerPushToken() throws Exception {
        mockMvc.perform(
                        put("/api/v1/users/me/push-tokens")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "token": "dXNlci1mY20tdG9rZW4tc2FtcGxl:APA91bH-sample"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "notification-push-token-register",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("푸시 토큰 등록")
                                .description(
                                        "이 기기의 FCM 토큰을 로그인 사용자에게 등록한다. 앱을 켤 때와 토큰이 바뀔 때마다 보낸다. 이미 등록된 토큰이면 그대로 두고, 다른 사용자에게 등록된 토큰이면 로그인 사용자로 옮긴다. 로그아웃하면 사용자의 토큰이 모두 지워진다. 본문 없이 204 로 답한다.")
                                .requestFields(
                                        fieldWithPath("token").type(STRING).description("FCM 토큰. 필수, 최대 512자"))
                                .build()));
    }
}
