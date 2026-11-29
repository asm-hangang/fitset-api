package com.fitset.admin.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.social.domain.Follow;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 사용자 관련 기능")
class AdminUserAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @Test
    @DisplayName("닉네임으로 찾으면 200과 일치하는 사용자를 응답한다")
    void getUsersByNickname() throws Exception {
        // given
        UUID jinho =
                userRepository.save(UserFixture.userEntity("jinho@fitset.app")).getId();
        userProfileRepository.save(UserProfileFixture.profile(jinho, "김진호"));
        UUID juhan =
                userRepository.save(UserFixture.userEntity("juhan@fitset.app")).getId();
        userProfileRepository.save(UserProfileFixture.profile(juhan, "이주한"));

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
    @DisplayName("이메일로 찾으면 프로필이 없는 사용자도 200과 닉네임 null 로 응답한다")
    void getUsersByEmail() throws Exception {
        // given
        UUID noProfile = userRepository
                .save(UserFixture.userEntity("new-user@fitset.app"))
                .getId();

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
    @DisplayName("검색어가 없으면 전체를 200 으로 응답한다")
    void getUsersWithoutKeyword() throws Exception {
        // given
        userRepository.save(UserFixture.userEntity("a@fitset.app"));
        userRepository.save(UserFixture.userEntity("b@fitset.app"));

        // when & then
        mockMvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    @DisplayName("사용자 상세를 조회하면 200과 프로필 및 활동 수를 응답한다")
    void getUser() throws Exception {
        // given
        UUID user =
                userRepository.save(UserFixture.userEntity("jinho@fitset.app")).getId();
        userProfileRepository.save(UserProfileFixture.profile(user, "김진호"));
        UUID other = userRepository.save(UserFixture.userEntity()).getId();
        saveBenchFeed(user);
        followRepository.save(new Follow(other, user));
        reportRepository.save(ReportFixture.report(other, ReportTargetType.USER, user, user));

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
}
