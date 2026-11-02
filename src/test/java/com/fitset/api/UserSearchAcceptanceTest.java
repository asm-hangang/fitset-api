package com.fitset.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.domain.social.follow.Follow;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("사용자 검색 관련 기능")
class UserSearchAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("닉네임으로 검색하면 검색어가 들어간 사용자를 닉네임순으로 팔로워 수와 내 팔로우 여부와 함께 준다")
    void searchUsers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID juhan = UUID.randomUUID();
        UUID juyoung = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(juhan, "이주한"));
        userProfileRepository.save(UserProfileFixture.profile(juyoung, "박주영"));
        userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "최유리"));
        followRepository.save(new Follow(me, juhan));

        // when & then
        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("nickname", "주"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].nickname").value("박주영"))
                .andExpect(jsonPath("$.items[0].followerCount").value(0))
                .andExpect(jsonPath("$.items[0].followedByMe").value(false))
                .andExpect(jsonPath("$.items[1].nickname").value("이주한"))
                .andExpect(jsonPath("$.items[1].followerCount").value(1))
                .andExpect(jsonPath("$.items[1].followedByMe").value(true))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("나는 검색 결과에서 빠진다")
    void searchExcludesMe() throws Exception {
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));

        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("nickname", "진호"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("검색어가 공백뿐이면 400 INVALID_REQUEST 를 응답한다")
    void searchWithBlankNickname() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .param("nickname", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("nickname"));
    }

    @Test
    @DisplayName("추천 친구는 아직 팔로우하지 않은 사용자를 팔로워 많은 순으로 준다")
    void getRecommendations() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID popular = UUID.randomUUID();
        UUID known = UUID.randomUUID();
        UUID newcomer = UUID.randomUUID();
        UUID alreadyFollowed = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(popular, "박서준"));
        userProfileRepository.save(UserProfileFixture.profile(known, "정하늘"));
        userProfileRepository.save(UserProfileFixture.profile(newcomer, "한지민"));
        userProfileRepository.save(UserProfileFixture.profile(alreadyFollowed, "이주한"));
        followRepository.save(new Follow(me, alreadyFollowed));
        followRepository.save(new Follow(known, popular));
        followRepository.save(new Follow(newcomer, popular));
        followRepository.save(new Follow(popular, known));
        followRepository.save(new Follow(popular, alreadyFollowed));

        // when & then
        mockMvc.perform(get("/api/v1/users/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].nickname").value("박서준"))
                .andExpect(jsonPath("$.items[0].followerCount").value(2))
                .andExpect(jsonPath("$.items[0].followedByMe").value(false))
                .andExpect(jsonPath("$.items[1].nickname").value("정하늘"))
                .andExpect(jsonPath("$.items[1].followerCount").value(1))
                .andExpect(jsonPath("$.items[2].nickname").value("한지민"))
                .andExpect(jsonPath("$.items[2].followerCount").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("추천 친구 페이지를 넘기면 그 다음부터 이어 준다")
    void getRecommendationsNextPage() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID popular = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(popular, "박서준"));
        userProfileRepository.save(UserProfileFixture.profile(other, "정하늘"));
        followRepository.save(new Follow(other, popular));

        // when & then
        mockMvc.perform(get("/api/v1/users/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("limit", "1"))
                .andExpect(jsonPath("$.items[0].nickname").value("박서준"))
                .andExpect(jsonPath("$.hasNext").value(true));
        mockMvc.perform(get("/api/v1/users/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("page", "1")
                        .param("limit", "1"))
                .andExpect(jsonPath("$.items[0].nickname").value("정하늘"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}
