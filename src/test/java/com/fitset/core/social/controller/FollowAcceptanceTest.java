package com.fitset.core.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.social.domain.Block;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("팔로우 관련 기능")
class FollowAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("팔로우하면 204 이고 상대의 팔로워 목록에 보인다")
    void followUser() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));

        // when
        mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].userId").value(me.toString()))
                .andExpect(jsonPath("$.items[0].nickname").value("김진호"));
        expectFollowerCount(me, target, 1);
    }

    @Test
    @DisplayName("이미 팔로우했으면 그대로 204 를 응답한다")
    void followUserTwice() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));
        saveFollow(me, target);

        // when
        mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items.length()").value(1));
        expectFollowerCount(me, target, 1);
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/users/{userId}/followers", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("팔로우를 취소하면 204 이고 팔로워 목록에서 빠진다")
    void unfollowUser() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));
        saveFollow(me, target);

        // when
        mockMvc.perform(delete("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items.length()").value(0));
        expectFollowerCount(me, target, 0);
    }

    @Test
    @DisplayName("팔로우한 적 없으면 그대로 204 를 응답하고 팔로워 수도 그대로다")
    void unfollowUserNotFollowed() throws Exception {
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));

        mockMvc.perform(delete("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        expectFollowerCount(me, target, 0);
    }

    @Test
    @DisplayName("팔로워 목록은 최근 팔로우한 순으로 팔로워 수와 내 팔로우 여부를 함께 준다")
    void getFollowers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID older = UUID.randomUUID();
        UUID newer = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));
        userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
        userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
        saveFollow(older, target);
        saveFollow(newer, target);
        saveFollow(me, older);
        saveFollow(target, older);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].nickname").value("박서준"))
                .andExpect(jsonPath("$.items[0].profileImageUrl").exists())
                .andExpect(jsonPath("$.items[0].followerCount").value(0))
                .andExpect(jsonPath("$.items[0].followedByMe").value(false))
                .andExpect(jsonPath("$.items[1].nickname").value("최유리"))
                .andExpect(jsonPath("$.items[1].followerCount").value(2))
                .andExpect(jsonPath("$.items[1].followedByMe").value(true))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("팔로워 목록은 페이지를 넘기면 그 다음부터 이어 준다")
    void getFollowersNextPage() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID older = UUID.randomUUID();
        UUID newer = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));
        userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
        userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
        saveFollow(older, target);
        saveFollow(newer, target);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("limit", "1"))
                .andExpect(jsonPath("$.items[0].nickname").value("박서준"))
                .andExpect(jsonPath("$.hasNext").value(true));
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .param("page", "1")
                        .param("limit", "1"))
                .andExpect(jsonPath("$.items[0].nickname").value("최유리"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("나와 차단 관계인 사용자는 팔로워 목록에서 빠진다")
    void getFollowersExcludesBlocked() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID blockedByMe = UUID.randomUUID();
        UUID blockingMe = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));
        userProfileRepository.save(UserProfileFixture.profile(blockedByMe, "내가차단한사람"));
        userProfileRepository.save(UserProfileFixture.profile(blockingMe, "나를차단한사람"));
        userProfileRepository.save(UserProfileFixture.profile(other, "최유리"));
        saveFollow(blockedByMe, target);
        saveFollow(blockingMe, target);
        saveFollow(other, target);
        blockRepository.save(new Block(me, blockedByMe));
        blockRepository.save(new Block(blockingMe, me));

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].nickname").value("최유리"));
    }

    @Test
    @DisplayName("팔로잉 목록은 사용자가 팔로우하는 사람을 최근 팔로우한 순으로 준다")
    void getFollowings() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID older = UUID.randomUUID();
        UUID newer = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target));
        userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
        userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
        saveFollow(target, older);
        saveFollow(target, newer);
        saveFollow(me, newer);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/followings", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].nickname").value("박서준"))
                .andExpect(jsonPath("$.items[0].followerCount").value(2))
                .andExpect(jsonPath("$.items[0].followedByMe").value(true))
                .andExpect(jsonPath("$.items[1].nickname").value("최유리"))
                .andExpect(jsonPath("$.items[1].followerCount").value(1))
                .andExpect(jsonPath("$.items[1].followedByMe").value(false))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("나와 차단 관계인 사용자는 팔로잉 목록에서 빠진다")
    void getFollowingsExcludesBlocked() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID blockedByMe = UUID.randomUUID();
        UUID blockingMe = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));
        userProfileRepository.save(UserProfileFixture.profile(blockedByMe, "내가차단한사람"));
        userProfileRepository.save(UserProfileFixture.profile(blockingMe, "나를차단한사람"));
        userProfileRepository.save(UserProfileFixture.profile(other, "최유리"));
        saveFollow(target, blockedByMe);
        saveFollow(target, blockingMe);
        saveFollow(target, other);
        blockRepository.save(new Block(me, blockedByMe));
        blockRepository.save(new Block(blockingMe, me));

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/followings", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].nickname").value("최유리"));
    }

    private void expectFollowerCount(UUID viewerId, UUID userId, long followerCount) throws Exception {
        mockMvc.perform(get("/api/v1/users/{userId}/profile", userId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.followerCount").value(followerCount));
    }
}
