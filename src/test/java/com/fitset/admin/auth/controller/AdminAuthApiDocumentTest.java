package com.fitset.admin.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("관리자 인증 API 문서")
class AdminAuthApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 인증";
    private static final String ACCESS_TOKEN =
            "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIwMTk5YTFiMi0wMDAwLTcwMDAtODAwMC0wMDAwMDAwMDAwYTEiLCJzY29wZSI6ImFkbWluIn0.signature";

    @Test
    @DisplayName("관리자 로그인")
    void login() throws Exception {
        given(adminAuthService.login(any())).willReturn(new AdminLoginResponse(ACCESS_TOKEN, 28800));

        mockMvc.perform(
                        post("/api/v1/admin/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "loginId": "operator",
                                  "password": "correct-horse-battery"
                                }"""))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-auth-login",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("관리자 로그인")
                                .description(
                                        "관리자 아이디·비밀번호를 확인해 관리자 토큰을 발급한다. 관리자 토큰은 /api/v1/admin/** 에서만 통하고, 앱 API 에서는 거부된다. 리프레시 토큰은 없다. 비밀번호를 5번 연속 틀리면 30분 동안 잠겨 맞는 비밀번호에도 401 ADMIN_LOGIN_LOCKED 를 응답한다.")
                                .requestFields(
                                        fieldWithPath("loginId").type(STRING).description("관리자 아이디. 필수"),
                                        fieldWithPath("password").type(STRING).description("비밀번호. 필수"))
                                .responseFields(
                                        fieldWithPath("tokenType").type(STRING).description("토큰 스킴. 항상 Bearer"),
                                        fieldWithPath("accessToken")
                                                .type(STRING)
                                                .description("관리자 액세스 토큰(JWT)"),
                                        fieldWithPath("accessTokenExpiresIn")
                                                .type(NUMBER)
                                                .description("액세스 토큰 유효 시간(초)"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 내 정보 조회")
    void getMe() throws Exception {
        given(adminAuthService.getMe(LOGIN_ADMIN_ID))
                .willReturn(new AdminMeResponse(LOGIN_ADMIN_ID, "operator", "운영자"));

        mockMvc.perform(get("/api/v1/admin/me").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-me",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("관리자 내 정보 조회")
                                .description("관리자 토큰의 주인을 돌려준다. 대시보드가 토큰이 아직 유효한지 확인할 때 쓴다.")
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("관리자 ID"),
                                        fieldWithPath("loginId").type(STRING).description("관리자 아이디"),
                                        fieldWithPath("name").type(STRING).description("관리자 이름"))
                                .build()));
    }
}
