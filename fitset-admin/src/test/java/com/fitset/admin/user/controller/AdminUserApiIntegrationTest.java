package com.fitset.admin.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.auth.AdminAccountPersister;
import com.fitset.core.domain.fixture.report.ReportPersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import com.fitset.core.domain.fixture.social.FollowPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import com.fitset.core.domain.report.ReportTargetType;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AdminUserApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = AdminAccountPersister.persistAdmin(em);
    }

    @Nested
    class 관리자는_사용자_목록을_검색할_수_있다 {

        @Test
        void 닉네임으로_찾으면_200과_일치하는_사용자() throws Exception {
            // given
            UUID jinho = UserPersister.persistUser(em, "jinho@fitset.app");
            UserPersister.persistProfile(em, jinho, "김진호");
            UUID juhan = UserPersister.persistUser(em, "juhan@fitset.app");
            UserPersister.persistProfile(em, juhan, "이주한");

            // when & then
            mockMvc.perform(get("/api/v1/admin/users")
                            .param("keyword", "진호")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(jinho.toString()))
                    .andExpect(jsonPath("$.items[0].nickname").value("김진호"))
                    .andExpect(jsonPath("$.items[0].email").value("jinho@fitset.app"))
                    .andExpect(jsonPath("$.items[0].provider").value("KAKAO"))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 이메일로_찾으면_프로필이_없는_사용자도_200과_닉네임_null() throws Exception {
            // given
            UUID noProfile = UserPersister.persistUser(em, "new-user@fitset.app");

            // when & then
            mockMvc.perform(get("/api/v1/admin/users")
                            .param("keyword", "new-user")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(noProfile.toString()))
                    .andExpect(jsonPath("$.items[0].nickname").doesNotExist());
        }

        @Test
        void 검색어가_없으면_전체를_200() throws Exception {
            // given
            UserPersister.persistUser(em, "a@fitset.app");
            UserPersister.persistUser(em, "b@fitset.app");

            // when & then
            mockMvc.perform(get("/api/v1/admin/users")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2));
        }
    }

    @Nested
    class 관리자는_사용자_상세를_조회할_수_있다 {

        @Test
        void 조회하면_200과_프로필_및_활동_수() throws Exception {
            // given
            UUID user = UserPersister.persistUser(em, "jinho@fitset.app");
            UserPersister.persistProfile(em, user, "김진호");
            UUID other = UserPersister.persistUser(em);
            FeedPersister.persistBenchFeed(em, user);
            FollowPersister.persistFollow(em, other, user);
            ReportPersister.persistReport(em, other, ReportTargetType.USER, user, user);

            // when & then
            mockMvc.perform(get("/api/v1/admin/users/{userId}", user)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(user.toString()))
                    .andExpect(jsonPath("$.email").value("jinho@fitset.app"))
                    .andExpect(jsonPath("$.profile.nickname").value("김진호"))
                    .andExpect(jsonPath("$.workoutCount").value(1))
                    .andExpect(jsonPath("$.feedCount").value(1))
                    .andExpect(jsonPath("$.followerCount").value(1))
                    .andExpect(jsonPath("$.followingCount").value(0))
                    .andExpect(jsonPath("$.reportedCount").value(1));
        }

        @Test
        void 없는_사용자면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/admin/users/{userId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }
}
