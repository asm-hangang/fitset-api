package com.fitset.api.social.block.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.follow.Follow;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class BlockApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID 기록(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }

    private UUID me;
    private UUID target;

    @BeforeEach
    void setUpUsers() {
        me = userRepository.save(UserFixture.userEntity()).getId();
        target = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));
    }

    private long blockCount() {
        em.flush();
        em.clear();
        return em.createQuery("select count(b) from Block b", Long.class).getSingleResult();
    }

    @Nested
    class 사용자는_다른_사용자를_차단할_수_있다 {

        @Test
        void 차단하면_204이고_서로의_팔로우가_끊긴다() throws Exception {
            // given
            followRepository.save(new Follow(me, target));
            followRepository.save(new Follow(target, me));

            // when
            mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(em.createQuery("select b from Block b", Block.class).getResultList())
                    .singleElement()
                    .satisfies(block -> {
                        assertThat(block.getBlockerId()).isEqualTo(me);
                        assertThat(block.getBlockedId()).isEqualTo(target);
                    });
            assertThat(em.createQuery("select count(f) from Follow f", Long.class).getSingleResult()).isZero();
        }

        @Test
        void 이미_차단했으면_그대로_204이고_한_건만_남는다() throws Exception {
            // given
            blockRepository.save(new Block(me, target));

            // when
            mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(blockCount()).isOne();
        }

        @Test
        void 자기_자신이면_400_BLOCK_SELF_NOT_ALLOWED() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", me)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BLOCK_SELF_NOT_ALLOWED"));
        }

        @Test
        void 없는_사용자면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_차단을_풀_수_있다 {

        @Test
        void 풀면_204이고_다시_프로필을_볼_수_있다() throws Exception {
            // given
            blockRepository.save(new Block(me, target));

            // when
            mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(blockCount()).isZero();
            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk());
        }

        @Test
        void 상대가_나를_차단한_것은_풀리지_않는다() throws Exception {
            // given
            blockRepository.save(new Block(target, me));

            // when
            mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(blockCount()).isOne();
        }
    }

    @Nested
    class 사용자는_차단한_사용자_목록을_볼_수_있다 {

        @Test
        void 내가_차단한_사용자만_닉네임과_함께_준다() throws Exception {
            // given
            UUID blocker = userRepository.save(UserFixture.userEntity()).getId();
            userProfileRepository.save(UserProfileFixture.profile(blocker, "박서준"));
            blockRepository.save(new Block(me, target));
            blockRepository.save(new Block(blocker, me));

            // when & then
            mockMvc.perform(get("/api/v1/users/me/blocks")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].userId").value(target.toString()))
                    .andExpect(jsonPath("$.items[0].nickname").value("이주한"))
                    .andExpect(jsonPath("$.items[0].blockedAt").isNotEmpty())
                    .andExpect(jsonPath("$.hasNext").value(false));
        }
    }

    @Nested
    class 차단_관계인_두_사용자는_서로를_볼_수_없다 {

        @Test
        void 내가_차단한_사용자의_프로필은_404_USER_NOT_FOUND() throws Exception {
            blockRepository.save(new Block(me, target));

            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 나를_차단한_사용자의_피드_목록은_404_USER_NOT_FOUND() throws Exception {
            blockRepository.save(new Block(target, me));

            mockMvc.perform(get("/api/v1/users/{userId}/feeds", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 차단_관계인_사용자의_피드_상세는_404_FEED_NOT_FOUND() throws Exception {
            UUID feedId = saveBenchFeed(target);
            blockRepository.save(new Block(target, me));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }

        @Test
        void 차단_관계인_사용자의_피드에는_댓글도_응원도_남길_수_없다() throws Exception {
            UUID feedId = saveBenchFeed(target);
            blockRepository.save(new Block(me, target));

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"" + FeedFixture.COMMENT_CONTENT + "\"}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }

        @Test
        void 나를_차단한_사용자는_팔로우할_수_없다() throws Exception {
            blockRepository.save(new Block(target, me));

            mockMvc.perform(post("/api/v1/users/{userId}/followers", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 다른_사람_피드_상세에서_차단_관계인_사용자의_댓글이_빠진다() throws Exception {
            // given
            UUID author = userRepository.save(UserFixture.userEntity()).getId();
            userProfileRepository.save(UserProfileFixture.profile(author, "박서준"));
            UUID feedId = saveBenchFeed(author);
            feedCommentRepository.save(new FeedComment(feedId, target, FeedFixture.COMMENT_CONTENT));
            UUID authorCommentId = feedCommentRepository.save(new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT)).getId();
            blockRepository.save(new Block(me, target));

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.feed.comments.length()").value(1))
                    .andExpect(jsonPath("$.feed.comments[0].id").value(authorCommentId.toString()));
        }

        @Test
        void 사용자_검색과_추천_친구에서_서로_빠진다() throws Exception {
            blockRepository.save(new Block(target, me));

            mockMvc.perform(get("/api/v1/users")
                            .param("nickname", "이주한")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
            mockMvc.perform(get("/api/v1/users/recommendations")
                            .header(HttpHeaders.AUTHORIZATION, bearer(target)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }
    }
}
