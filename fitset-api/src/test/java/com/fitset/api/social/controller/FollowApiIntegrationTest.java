package com.fitset.api.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.social.FollowPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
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
            UserPersister.persistProfile(em, me, "김진호");
            UserPersister.persistProfile(em, target, "이주한");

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);
            FollowPersister.persistFollow(em, me, target);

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
        void 자기_자신이면_400_FOLLOW_SELF_NOT_ALLOWED() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);

            mockMvc.perform(post("/api/v1/users/{userId}/followers", me)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("FOLLOW_SELF_NOT_ALLOWED"));
        }

        @Test
        void 상대가_없으면_404_USER_NOT_FOUND() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);

            mockMvc.perform(post("/api/v1/users/{userId}/followers", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 내_프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, target);

            mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);
            FollowPersister.persistFollow(em, me, target);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);

            mockMvc.perform(delete("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 상대가_없으면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/users/{userId}/followers", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);
            UserPersister.persistProfile(em, older, "최유리");
            UserPersister.persistProfile(em, newer, "박서준");
            FollowPersister.persistFollow(em, older, target);
            FollowPersister.persistFollow(em, newer, target);
            FollowPersister.persistFollow(em, me, older);
            FollowPersister.persistFollow(em, target, older);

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
            UserPersister.persistProfile(em, target);
            UserPersister.persistProfile(em, older, "최유리");
            UserPersister.persistProfile(em, newer, "박서준");
            FollowPersister.persistFollow(em, older, target);
            FollowPersister.persistFollow(em, newer, target);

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
        void 사용자가_없으면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/{userId}/followers", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, target);

            mockMvc.perform(get("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("limit", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target);
            UserPersister.persistProfile(em, older, "최유리");
            UserPersister.persistProfile(em, newer, "박서준");
            FollowPersister.persistFollow(em, target, older);
            FollowPersister.persistFollow(em, target, newer);
            FollowPersister.persistFollow(em, me, newer);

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
        void 사용자가_없으면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/{userId}/followings", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_닉네임으로_사용자를_찾을_수_있다 {

        @Test
        void 검색어가_들어간_사용자를_닉네임순으로_팔로워_수와_내_팔로우_여부와_함께_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID juhan = UUID.randomUUID();
            UUID juyoung = UUID.randomUUID();
            UserPersister.persistProfile(em, me, "김진호");
            UserPersister.persistProfile(em, juhan, "이주한");
            UserPersister.persistProfile(em, juyoung, "박주영");
            UserPersister.persistProfile(em, UUID.randomUUID(), "최유리");
            FollowPersister.persistFollow(em, me, juhan);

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
            UserPersister.persistProfile(em, me, "김진호");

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
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, popular, "박서준");
            UserPersister.persistProfile(em, known, "정하늘");
            UserPersister.persistProfile(em, newcomer, "한지민");
            UserPersister.persistProfile(em, alreadyFollowed, "이주한");
            FollowPersister.persistFollow(em, me, alreadyFollowed);
            FollowPersister.persistFollow(em, known, popular);
            FollowPersister.persistFollow(em, newcomer, popular);
            FollowPersister.persistFollow(em, popular, known);
            FollowPersister.persistFollow(em, popular, alreadyFollowed);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, popular, "박서준");
            UserPersister.persistProfile(em, other, "정하늘");
            FollowPersister.persistFollow(em, other, popular);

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
