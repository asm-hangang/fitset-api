package com.fitset.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.ApiDocumentTestSupport;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.LoginResult;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

class AuthApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "인증";
    private static final String ACCESS_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIwMTk5YTFiMi0wMDAwLTcwMDAtODAwMC0wMDAwMDAwMDAwMDEifQ.signature";
    private static final String REFRESH_TOKEN = "3f2b9c1e-7a4d-4e8b-9c2a-1d5e6f7a8b9c";

    @Test
    void 소셜_로그인() throws Exception {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-3812345678", "fitset.user@kakao.com");
        ReflectionTestUtils.setField(user, "id", LOGIN_USER_ID);
        given(authService.login(any()))
                .willReturn(new LoginResult(new RegisteredUser(user, true),
                        new AuthToken(ACCESS_TOKEN, REFRESH_TOKEN, 900), false));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "KAKAO",
                                  "providerToken": "kakao-access-token-from-sdk",
                                  "agreedToPrivacyPolicy": true
                                }"""))
                .andExpect(status().isOk())
                .andDo(document("auth-login", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("소셜 로그인/가입")
                        .description("소셜 공급자 토큰을 검증해 로그인하고, 최초면 가입 후 앱 JWT 를 발급한다. 최초 가입 여부는 응답의 isNewUser 가 말한다.")
                        .requestFields(
                                fieldWithPath("provider").type(STRING).description("소셜 공급자 (KAKAO·GOOGLE, 대소문자 무관). 필수"),
                                fieldWithPath("providerToken").type(STRING).description("소셜 SDK 가 준 공급자 토큰. 필수"),
                                fieldWithPath("agreedToPrivacyPolicy").type(BOOLEAN).description("개인정보 처리방침 동의 여부. 필수, false 면 거부된다"))
                        .responseFields(
                                fieldWithPath("tokenType").type(STRING).description("토큰 스킴. 항상 Bearer"),
                                fieldWithPath("accessToken").type(STRING).description("액세스 토큰(JWT)"),
                                fieldWithPath("refreshToken").type(STRING).description("리프레시 토큰"),
                                fieldWithPath("accessTokenExpiresIn").type(NUMBER).description("액세스 토큰 유효 시간(초)"),
                                fieldWithPath("isNewUser").type(BOOLEAN).description("이번 요청으로 새로 가입했는지 여부"),
                                fieldWithPath("hasProfile").type(BOOLEAN).description("프로필을 이미 만들었는지 여부"),
                                fieldWithPath("user").type(OBJECT).description("로그인한 사용자"),
                                fieldWithPath("user.id").type(STRING).description("사용자 ID"),
                                fieldWithPath("user.provider").type(STRING).description("소셜 공급자 (KAKAO·GOOGLE)"),
                                fieldWithPath("user.email").type(STRING).description("소셜 계정 이메일"))
                        .build()));
    }

    @Test
    void 액세스_토큰_재발급() throws Exception {
        given(authService.refresh(any())).willReturn(new AuthToken(ACCESS_TOKEN, REFRESH_TOKEN, 900));

        mockMvc.perform(post("/api/v1/auth/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "1c9e8d7f-2b3a-4c5d-8e9f-0a1b2c3d4e5f"
                                }"""))
                .andExpect(status().isOk())
                .andDo(document("auth-token-refresh", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("액세스 토큰 재발급")
                        .description("유효한 refresh 토큰으로 새 access 토큰을 발급한다(refresh 회전). 보낸 refresh 토큰은 더 쓸 수 없고 응답의 새 refresh 토큰을 써야 한다.")
                        .requestFields(
                                fieldWithPath("refreshToken").type(STRING).description("발급받은 리프레시 토큰. 필수"))
                        .responseFields(
                                fieldWithPath("tokenType").type(STRING).description("토큰 스킴. 항상 Bearer"),
                                fieldWithPath("accessToken").type(STRING).description("새 액세스 토큰(JWT)"),
                                fieldWithPath("refreshToken").type(STRING).description("새 리프레시 토큰"),
                                fieldWithPath("accessTokenExpiresIn").type(NUMBER).description("액세스 토큰 유효 시간(초)"))
                        .build()));
    }

    @Test
    void 로그아웃() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document("auth-logout", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("로그아웃")
                        .description("현재 사용자의 refresh 토큰을 무효화하고 등록된 푸시 토큰도 모두 지운다. 본문 없이 204 로 답한다.")
                        .build()));
    }

    @Test
    void 회원_탈퇴() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document("auth-withdraw", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("회원 탈퇴")
                        .description("현재 사용자와 그 사용자의 프로필·운동 기록·루틴·체중·설정·피드·댓글·좋아요·팔로우·알림·토큰을 모두 지운다. "
                                + "다른 사용자 피드에 단 댓글·좋아요와, 내 피드·댓글에 다른 사용자가 남긴 댓글·좋아요도 함께 지운다. "
                                + "카카오 사용자는 서버가 카카오 연결 끊기(unlink)도 함께 하므로 앱에서 따로 부르지 않아도 된다. 되돌릴 수 없다. 본문 없이 204 로 답한다.")
                        .build()));
    }
}
