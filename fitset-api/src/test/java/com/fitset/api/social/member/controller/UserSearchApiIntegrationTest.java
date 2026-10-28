package com.fitset.api.social.member.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.Follow;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class UserSearchApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_닉네임으로_사용자를_찾을_수_있다 {

        @Test
        void 검색어가_들어간_사용자를_닉네임순으로_팔로워_수와_내_팔로우_여부와_함께_준다() throws Exception {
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
        void 나는_검색_결과에서_빠진다() throws Exception {
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));

            mockMvc.perform(get("/api/v1/users")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .param("nickname", "진호"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 검색어가_공백뿐이면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("nickname", "  "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.details[0].field").value("nickname"));
        }

        @Test
        void 검색어가_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_추천_친구를_볼_수_있다 {

        @Test
        void 아직_팔로우하지_않은_사용자를_팔로워_많은_순으로_준다() throws Exception {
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
        void 페이지를_넘기면_그_다음부터_이어_준다() throws Exception {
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
}
