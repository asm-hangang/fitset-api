package com.fitset.api.admin.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.domain.fixture.auth.AdminAccountPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class AdminAuthApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 관리자는_아이디와_비밀번호로_로그인할_수_있다 {

        @Test
        void 아이디와_비밀번호가_맞으면_200과_관리자_토큰() throws Exception {
            // given
            AdminAccountPersister.persistAdmin(em);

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
        void 비밀번호가_틀리면_401_ADMIN_LOGIN_FAILED() throws Exception {
            // given
            AdminAccountPersister.persistAdmin(em);

            // when & then
            mockMvc.perform(post("/api/v1/admin/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"loginId":"%s","password":"wrong-password"}""".formatted(
                                    AdminAccountFixture.LOGIN_ID)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("ADMIN_LOGIN_FAILED"));
        }

        @Test
        void 없는_아이디면_401_ADMIN_LOGIN_FAILED() throws Exception {
            mockMvc.perform(post("/api/v1/admin/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"loginId":"nobody","password":"whatever"}"""))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("ADMIN_LOGIN_FAILED"));
        }
    }

    @Nested
    class 관리자_API_는_관리자_토큰으로만_호출할_수_있다 {

        @Test
        void 관리자_토큰이면_200과_내_정보() throws Exception {
            // given
            UUID adminId = AdminAccountPersister.persistAdmin(em);

            // when & then
            mockMvc.perform(get("/api/v1/admin/me")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(adminId.toString()))
                    .andExpect(jsonPath("$.loginId").value(AdminAccountFixture.LOGIN_ID))
                    .andExpect(jsonPath("$.name").value(AdminAccountFixture.NAME));
        }

        @Test
        void 앱_사용자_토큰이면_401_UNAUTHORIZED() throws Exception {
            // given
            UUID userId = UserPersister.persistUser(em);

            // when & then
            mockMvc.perform(get("/api/v1/admin/me")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        @Test
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/admin/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        @Test
        void 관리자_토큰으로_앱_API_를_부르면_401_UNAUTHORIZED() throws Exception {
            // given
            UUID adminId = AdminAccountPersister.persistAdmin(em);

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isUnauthorized());
        }
    }
}
