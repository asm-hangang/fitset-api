package com.fitset.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** 선점은 Redis 에 남아 트랜잭션 롤백으로 지워지지 않으므로 시나리오마다 다른 닉네임을 쓴다. */
@DisplayName("닉네임 중복확인 관련 기능")
class NicknameAvailabilityAcceptanceTest extends AcceptanceTestSupport {

    private ResultActions check(UUID userId, String nickname) throws Exception {
        return mockMvc.perform(get("/api/v1/users/nickname-availability")
                .param("nickname", nickname)
                .header(HttpHeaders.AUTHORIZATION, bearer(userId)));
    }

    @Test
    @DisplayName("아무도 쓰지 않는 닉네임이면 200과 사용 가능을 응답한다")
    void availableWhenUnused() throws Exception {
        check(UUID.randomUUID(), "신규닉네임1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @DisplayName("다른 사람이 프로필에 쓰는 닉네임이면 사용 불가를 응답한다")
    void unavailableWhenUsedByOther() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "기존닉네임2"));

        check(UUID.randomUUID(), "기존닉네임2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    @DisplayName("대소문자만 다른 닉네임도 사용 불가를 응답한다")
    void unavailableWhenOnlyCaseDiffers() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "Lifter03"));

        check(UUID.randomUUID(), "lifter03")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    @DisplayName("지금 내가 쓰는 닉네임은 사용 가능을 응답한다")
    void availableWhenMyOwnNickname() throws Exception {
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "내닉네임4"));

        check(me, "내닉네임4")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @DisplayName("사용 가능을 받은 닉네임은 다른 사람에게는 사용 불가이고 본인에게는 계속 사용 가능이다")
    void reservedForTenMinutesAfterAvailable() throws Exception {
        UUID first = UUID.randomUUID();
        check(first, "선점닉네임5").andExpect(jsonPath("$.available").value(true));

        check(UUID.randomUUID(), "선점닉네임5").andExpect(jsonPath("$.available").value(false));
        check(first, "선점닉네임5").andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @DisplayName("닉네임이 1자면 400 INVALID_REQUEST 를 응답한다")
    void invalidWhenOneCharacter() throws Exception {
        check(UUID.randomUUID(), "헬")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("운영자 사칭 단어가 들어가면 400 NICKNAME_NOT_ALLOWED 를 응답한다")
    void notAllowedWhenReservedWord() throws Exception {
        check(UUID.randomUUID(), "FitSet공식")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NICKNAME_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("nickname 파라미터가 없으면 400 INVALID_REQUEST 를 응답한다")
    void invalidWhenNicknameMissing() throws Exception {
        mockMvc.perform(get("/api/v1/users/nickname-availability")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("토큰이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/nickname-availability").param("nickname", "신규닉네임9"))
                .andExpect(status().isUnauthorized());
    }
}
