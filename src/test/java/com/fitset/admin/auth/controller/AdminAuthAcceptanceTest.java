package com.fitset.admin.auth.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.user.UserFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("관리자 인증 관련 기능")
class AdminAuthAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("아이디와 비밀번호가 맞으면 200과 관리자 토큰을 응답한다")
    void login() throws Exception {
        // given
        adminAccountRepository.save(AdminAccountFixture.admin());

        // when & then
        mockMvc.perform(post("/api/v1/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"%s","password":"%s"}""".formatted(
                                AdminAccountFixture.LOGIN_ID, AdminAccountFixture.PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.accessTokenExpiresIn").value(28800));
    }

    @Test
    @DisplayName("관리자 토큰이면 200과 내 정보를 응답한다")
    void getMe() throws Exception {
        // given
        UUID adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();

        // when & then
        mockMvc.perform(get("/api/v1/admin/me")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adminId.toString()))
                .andExpect(jsonPath("$.loginId").value(AdminAccountFixture.LOGIN_ID))
                .andExpect(jsonPath("$.name").value(AdminAccountFixture.NAME));
    }

    @Test
    @DisplayName("앱 사용자 토큰이면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithUserToken() throws Exception {
        // given
        UUID userId = userRepository.save(UserFixture.userEntity()).getId();

        // when & then
        mockMvc.perform(get("/api/v1/admin/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("토큰이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/admin/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
