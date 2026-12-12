package com.fitset.core.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("인증 API 문서")
class AuthApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "인증";
    private static final String ACCESS_TOKEN =
            "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIwMTk5YTFiMi0wMDAwLTcwMDAtODAwMC0wMDAwMDAwMDAwMDEifQ.signature";
    private static final String REFRESH_TOKEN = "3f2b9c1e-7a4d-4e8b-9c2a-1d5e6f7a8b9c";

    @Test
    @DisplayName("소셜 로그인")
    void login() throws Exception {
        given(authenticationService.login(any()))
                .willReturn(new LoginResponse(
                        "Bearer",
                        ACCESS_TOKEN,
                        REFRESH_TOKEN,
                        900,
                        true,
                        false,
                        false,
                        new LoginResponse.UserResponse(LOGIN_USER_ID, "KAKAO", "fitset.user@kakao.com")));

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "provider": "KAKAO",
                                  "providerToken": "kakao-access-token-from-sdk",
                                  "consent": {
                                    "version": "2026-10-23",
                                    "ageOver14": true,
                                    "terms": true,
                                    "sensitiveHealth": true,
                                    "analytics": false
                                  }
                                }"""))
                .andExpect(status().isOk())
                .andDo(document(
                        "auth-login",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("소셜 로그인/가입")
                                .description(
                                        """
                                소셜 공급자 토큰을 검증해 로그인하고, 최초면 가입 후 앱 JWT 를 발급한다. 최초 가입 여부는 응답의 isNewUser 가 말한다.
                                처음 보는 계정은 consent 가 있어야 가입된다 — 없으면 403 CONSENT_REQUIRED 를 돌려주고 계정을 만들지 않으므로, \
                                앱은 동의 화면을 거친 뒤 consent 를 담아 같은 요청을 다시 보낸다. 이미 가입한 계정은 consent 없이 로그인된다.
                                필수 항목(ageOver14·terms·sensitiveHealth)을 거부하면 403 CONSENT_REQUIRED, version 이 현재와 다르면 409 CONSENT_VERSION_OUTDATED.""")
                                .requestFields(
                                        fieldWithPath("provider")
                                                .type(STRING)
                                                .description("소셜 공급자 (KAKAO·GOOGLE, 대소문자 무관). 필수"),
                                        fieldWithPath("providerToken")
                                                .type(STRING)
                                                .description("소셜 SDK 가 준 공급자 토큰. 필수"),
                                        fieldWithPath("authorizationCode")
                                                .type(STRING)
                                                .description(
                                                        "Apple 로그인의 ASAuthorization authorizationCode. 로그인이 성공했을 때만 서버가 교환해 refresh token 을 보관하고 탈퇴 때 revoke 한다. 403(동의 필요) 응답을 받았으면 동의 뒤 같은 코드로 다시 보내면 된다. 다른 공급자는 생략")
                                                .optional(),
                                        fieldWithPath("consent")
                                                .type(OBJECT)
                                                .description("가입 동의. 처음 보는 계정이면 필수, 이미 가입한 계정이면 무시")
                                                .optional(),
                                        fieldWithPath("consent.version")
                                                .type(STRING)
                                                .description(
                                                        "동의 화면 버전. GET /api/v1/users/me/consents 의 version 과 같아야 한다"),
                                        fieldWithPath("consent.ageOver14")
                                                .type(BOOLEAN)
                                                .description("[필수] 만 14세 이상"),
                                        fieldWithPath("consent.terms")
                                                .type(BOOLEAN)
                                                .description("[필수] 이용약관"),
                                        fieldWithPath("consent.sensitiveHealth")
                                                .type(BOOLEAN)
                                                .description("[필수] 건강 관련 민감정보 처리"),
                                        fieldWithPath("consent.analytics")
                                                .type(BOOLEAN)
                                                .description("[선택] 이용 통계 수집"))
                                .responseFields(
                                        fieldWithPath("tokenType").type(STRING).description("토큰 스킴. 항상 Bearer"),
                                        fieldWithPath("accessToken")
                                                .type(STRING)
                                                .description("액세스 토큰(JWT)"),
                                        fieldWithPath("refreshToken")
                                                .type(STRING)
                                                .description("리프레시 토큰"),
                                        fieldWithPath("accessTokenExpiresIn")
                                                .type(NUMBER)
                                                .description("액세스 토큰 유효 시간(초)"),
                                        fieldWithPath("isNewUser").type(BOOLEAN).description("이번 요청으로 새로 가입했는지 여부"),
                                        fieldWithPath("hasProfile")
                                                .type(BOOLEAN)
                                                .description("프로필을 이미 만들었는지 여부"),
                                        fieldWithPath("consentRequired")
                                                .type(BOOLEAN)
                                                .description(
                                                        "현재 버전의 동의 화면에 다시 동의해야 하는지 여부. 약관이 바뀌면 참이 되고, PUT /api/v1/users/me/consents 로 동의한다"),
                                        fieldWithPath("user").type(OBJECT).description("로그인한 사용자"),
                                        fieldWithPath("user.id").type(STRING).description("사용자 ID"),
                                        fieldWithPath("user.provider")
                                                .type(STRING)
                                                .description("소셜 공급자 (KAKAO·GOOGLE)"),
                                        fieldWithPath("user.email").type(STRING).description("소셜 계정 이메일"))
                                .build()));
    }

    @Test
    @DisplayName("액세스 토큰 재발급")
    void refresh() throws Exception {
        given(tokenService.refresh(any())).willReturn(new TokenResponse(ACCESS_TOKEN, REFRESH_TOKEN, 900));

        mockMvc.perform(
                        post("/api/v1/auth/token/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "refreshToken": "1c9e8d7f-2b3a-4c5d-8e9f-0a1b2c3d4e5f"
                                }"""))
                .andExpect(status().isOk())
                .andDo(document(
                        "auth-token-refresh",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("액세스 토큰 재발급")
                                .description(
                                        "유효한 refresh 토큰으로 새 access 토큰을 발급한다(refresh 회전). 보낸 refresh 토큰은 더 쓸 수 없고 응답의 새 refresh 토큰을 써야 한다.")
                                .requestFields(fieldWithPath("refreshToken")
                                        .type(STRING)
                                        .description("발급받은 리프레시 토큰. 필수"))
                                .responseFields(
                                        fieldWithPath("tokenType").type(STRING).description("토큰 스킴. 항상 Bearer"),
                                        fieldWithPath("accessToken")
                                                .type(STRING)
                                                .description("새 액세스 토큰(JWT)"),
                                        fieldWithPath("refreshToken")
                                                .type(STRING)
                                                .description("새 리프레시 토큰"),
                                        fieldWithPath("accessTokenExpiresIn")
                                                .type(NUMBER)
                                                .description("액세스 토큰 유효 시간(초)"))
                                .build()));
    }

    @Test
    @DisplayName("로그아웃")
    void logout() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "auth-logout",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("로그아웃")
                                .description("현재 사용자의 refresh 토큰을 무효화하고 등록된 푸시 토큰도 모두 지운다. 본문 없이 204 로 답한다.")
                                .build()));
    }
}
