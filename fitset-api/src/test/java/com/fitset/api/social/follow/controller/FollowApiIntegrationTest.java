package com.fitset.api.social.follow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.follow.Follow;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class FollowApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_다른_사용자를_팔로우할_수_있다 {

        @Test
        void 팔로우하면_204이고_상대의_팔로워_목록에_보인다() throws Exception {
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
        }

        @Test
        void 이미_팔로우했으면_그대로_204() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(target));
            followRepository.save(new Follow(me, target));

            // when
            mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items.length()").value(1));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/users/{userId}/followers", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    class 사용자는_팔로우를_취소할_수_있다 {

        @Test
        void 취소하면_204이고_팔로워_목록에서_빠진다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(target));
            followRepository.save(new Follow(me, target));

            // when
            mockMvc.perform(delete("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 팔로우한_적_없으면_그대로_204() throws Exception {
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(target));

            mockMvc.perform(delete("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    class 사용자는_팔로워_목록을_조회할_수_있다 {

        @Test
        void 최근_팔로우한_순으로_팔로워_수와_내_팔로우_여부를_함께_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UUID older = UUID.randomUUID();
            UUID newer = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(target));
            userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
            userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
            followRepository.save(new Follow(older, target));
            followRepository.save(new Follow(newer, target));
            followRepository.save(new Follow(me, older));
            followRepository.save(new Follow(target, older));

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
        void 페이지를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UUID older = UUID.randomUUID();
            UUID newer = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(target));
            userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
            userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
            followRepository.save(new Follow(older, target));
            followRepository.save(new Follow(newer, target));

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
        void 나와_차단_관계인_사용자는_팔로워_목록에서_빠진다() throws Exception {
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
            followRepository.save(new Follow(blockedByMe, target));
            followRepository.save(new Follow(blockingMe, target));
            followRepository.save(new Follow(other, target));
            blockRepository.save(new Block(me, blockedByMe));
            blockRepository.save(new Block(blockingMe, me));

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].nickname").value("최유리"));
        }
    }

    @Nested
    class 사용자는_팔로잉_목록을_조회할_수_있다 {

        @Test
        void 사용자가_팔로우하는_사람을_최근_팔로우한_순으로_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UUID older = UUID.randomUUID();
            UUID newer = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(target));
            userProfileRepository.save(UserProfileFixture.profile(older, "최유리"));
            userProfileRepository.save(UserProfileFixture.profile(newer, "박서준"));
            followRepository.save(new Follow(target, older));
            followRepository.save(new Follow(target, newer));
            followRepository.save(new Follow(me, newer));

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
        void 나와_차단_관계인_사용자는_팔로잉_목록에서_빠진다() throws Exception {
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
            followRepository.save(new Follow(target, blockedByMe));
            followRepository.save(new Follow(target, blockingMe));
            followRepository.save(new Follow(target, other));
            blockRepository.save(new Block(me, blockedByMe));
            blockRepository.save(new Block(blockingMe, me));

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/followings", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].nickname").value("최유리"));
        }
    }
}
