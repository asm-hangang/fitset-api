package com.fitset.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("사용자 프로필 관련 기능")
class UserProfileAcceptanceTest extends AcceptanceTestSupport {

    private String profileBody() {
        return """
                {
                  "nickname": "헬창러",
                  "profileImageUrl": "https://placehold.co/200x200?text=FitSet",
                  "gender": "MALE",
                  "birthDate": "1998-03-21",
                  "height": 175.5,
                  "weight": 72.4,
                  "workoutGoal": "HYPERTROPHY",
                  "level": "INTERMEDIATE"
                }""";
    }

    private String updateBody() {
        return """
                {
                  "nickname": "헬창러",
                  "profileImageUrl": "https://placehold.co/200x200?text=FitSet",
                  "gender": "MALE",
                  "birthDate": "1998-03-21",
                  "height": 175.5,
                  "workoutGoal": "HYPERTROPHY",
                  "level": "INTERMEDIATE"
                }""";
    }

    @Test
    @DisplayName("내 프로필을 조회하면 200과 프로필을 응답한다")
    void getMyProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.nickname").value(UserProfileFixture.nicknameOf(userId)))
                .andExpect(jsonPath("$.profileImageUrl").value("https://placehold.co/200x200?text=FitSet"))
                .andExpect(jsonPath("$.gender").value("MALE"))
                .andExpect(jsonPath("$.birthDate").value("1998-03-21"))
                .andExpect(jsonPath("$.height").value(175.5))
                .andExpect(jsonPath("$.workoutGoal").value("HYPERTROPHY"))
                .andExpect(jsonPath("$.level").value("INTERMEDIATE"));
    }

    @Test
    @DisplayName("관리자 토큰이면 401 UNAUTHORIZED 를 응답한다")
    void getMyProfileWithAdminToken() throws Exception {
        // given
        UUID adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();

        // when & then
        mockMvc.perform(get("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("온보딩에서 함께 보낸 체중은 체중 기록으로 남는다")
    void createProfileSavesBodyWeight() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        // when
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody()))
                .andExpect(status().isCreated());

        // then
        mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].weight").value(72.4));
    }

    @Test
    @DisplayName("체중이 없으면 400 INVALID_REQUEST 를 응답한다")
    void createProfileWithoutWeight() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("\"weight\": 72.4", "\"weight\": null")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("닉네임이 1자면 400 INVALID_REQUEST 를 응답한다")
    void createProfileWithOneCharacterNickname() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("\"헬창러\"", "\"헬\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("닉네임에 기호가 들어가면 400 INVALID_REQUEST 를 응답한다")
    void createProfileWithSymbolNickname() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("\"헬창러\"", "\"헬창러!\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("프로필 사진 URL 이 http 이거나 허용하지 않는 호스트면 400 INVALID_REQUEST 를 응답한다")
    void createProfileWithDisallowedImageUrl() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("https://placehold.co", "http://placehold.co")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("https://placehold.co", "https://evil.example.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("닉네임에 운영자 사칭 단어가 들어가면 400 NICKNAME_NOT_ALLOWED 를 응답한다")
    void createProfileWithReservedWordNickname() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("\"헬창러\"", "\"FitSet공식\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NICKNAME_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("다른 사람이 쓰는 닉네임으로 프로필을 만들면 409 NICKNAME_DUPLICATED 를 응답한다")
    void createProfileWithNicknameUsedByOther() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "헬창러"));

        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NICKNAME_DUPLICATED"));
    }

    @Test
    @DisplayName("다른 사람이 중복확인으로 선점한 닉네임으로 프로필을 만들면 409 NICKNAME_DUPLICATED 를 응답한다")
    void createProfileWithNicknameReservedByOther() throws Exception {
        // given
        mockMvc.perform(get("/api/v1/users/nickname-availability")
                        .param("nickname", "먼저찜한닉네임")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(jsonPath("$.available").value(true));

        // when & then
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody().replace("\"헬창러\"", "\"먼저찜한닉네임\"")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NICKNAME_DUPLICATED"));
    }

    @Test
    @DisplayName("프로필을 생성하면 201과 만들어진 식별자만 응답한다")
    void createProfile() throws Exception {
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profileId").exists())
                .andExpect(jsonPath("$.nickname").doesNotExist());
    }

    @Test
    @DisplayName("만든 프로필은 조회로 다시 읽힌다")
    void readCreatedProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileBody()))
                .andExpect(status().isCreated());

        // when & then
        mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("헬창러"))
                .andExpect(jsonPath("$.height").value(175.5));
    }

    @Test
    @DisplayName("프로필을 전체 수정하면 204 이고 본문이 없다")
    void updateProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        String body = updateBody().replace("\"헬창러\"", "\"벌크왕\"");

        // when & then
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("닉네임을 그대로 두고 수정하면 204 를 응답한다")
    void updateProfileKeepingOwnNickname() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId, "헬창러"));

        // when & then
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("다른 사람이 쓰는 닉네임으로 수정하면 409 NICKNAME_DUPLICATED 를 응답한다")
    void updateProfileWithNicknameUsedByOther() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "벌크왕"));

        // when & then
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody().replace("\"헬창러\"", "\"벌크왕\"")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NICKNAME_DUPLICATED"));
    }

    @Test
    @DisplayName("교체한 프로필은 조회로 다시 읽힌다")
    void readUpdatedProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody().replace("\"헬창러\"", "\"벌크왕\"")))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("벌크왕"));
    }

    @Test
    @DisplayName("닉네임이 13자면 400 INVALID_REQUEST 를 응답한다")
    void updateProfileWithThirteenCharacterNickname() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        String body = updateBody().replace("\"헬창러\"", "\"열세글자가넘는닉네임열세글자\"");

        // when & then
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("nickname 이 비면 400 INVALID_REQUEST 를 응답한다")
    void updateProfileWithBlankNickname() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        String body = updateBody().replace("\"헬창러\"", "\"\"");

        // when & then
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
