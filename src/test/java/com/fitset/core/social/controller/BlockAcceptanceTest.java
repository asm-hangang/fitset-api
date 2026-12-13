package com.fitset.core.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("차단 관련 기능")
class BlockAcceptanceTest extends AcceptanceTestSupport {

    private UUID workoutIdOf(UUID feedId) {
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

    @Test
    @DisplayName("차단하면 204 이고 서로의 팔로우가 끊기며 팔로워 수도 줄어든다")
    void blockUser() throws Exception {
        // given
        saveFollow(me, target);
        saveFollow(target, me);

        // when
        mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        assertThat(em.createQuery("select b from Block b", Block.class).getResultList())
                .singleElement()
                .satisfies(block -> {
                    assertThat(block.getBlockerId()).isEqualTo(me);
                    assertThat(block.getBlockedId()).isEqualTo(target);
                });
        assertThat(em.createQuery("select count(f) from Follow f", Long.class).getSingleResult())
                .isZero();
        assertThat(userProfileRepository.findByUserId(me).orElseThrow().getFollowerCount())
                .isZero();
        assertThat(userProfileRepository.findByUserId(target).orElseThrow().getFollowerCount())
                .isZero();
    }

    @Test
    @DisplayName("이미 차단했으면 그대로 204 이고 한 건만 남는다")
    void blockUserTwice() throws Exception {
        // given
        blockRepository.save(new Block(me, target));

        // when
        mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        assertThat(blockCount()).isOne();
    }

    @Test
    @DisplayName("차단을 풀면 204 이고 다시 프로필을 볼 수 있다")
    void unblockUser() throws Exception {
        // given
        blockRepository.save(new Block(me, target));

        // when
        mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        assertThat(blockCount()).isZero();
        mockMvc.perform(get("/api/v1/users/{userId}/profile", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("상대가 나를 차단한 것은 풀리지 않는다")
    void unblockUserKeepsOppositeBlock() throws Exception {
        // given
        blockRepository.save(new Block(target, me));

        // when
        mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        assertThat(blockCount()).isOne();
    }

    @Test
    @DisplayName("차단 목록은 내가 차단한 사용자만 닉네임과 함께 준다")
    void getBlockedUsers() throws Exception {
        // given
        UUID blocker = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(blocker, "박서준"));
        blockRepository.save(new Block(me, target));
        blockRepository.save(new Block(blocker, me));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/blocks").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].userId").value(target.toString()))
                .andExpect(jsonPath("$.items[0].nickname").value("이주한"))
                .andExpect(jsonPath("$.items[0].blockedAt").isNotEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("내가 차단한 사용자의 프로필은 404 USER_NOT_FOUND 를 응답한다")
    void getProfileOfBlockedUser() throws Exception {
        blockRepository.save(new Block(me, target));

        mockMvc.perform(get("/api/v1/users/{userId}/profile", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("나를 차단한 사용자의 피드 목록은 404 USER_NOT_FOUND 를 응답한다")
    void getFeedsOfBlockingUser() throws Exception {
        blockRepository.save(new Block(target, me));

        mockMvc.perform(get("/api/v1/users/{userId}/feeds", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("차단 관계인 사용자의 피드 상세는 404 FEED_NOT_FOUND 를 응답한다")
    void getFeedDetailOfBlockedUser() throws Exception {
        UUID feedId = saveBenchFeed(target);
        blockRepository.save(new Block(target, me));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
    }

    @Test
    @DisplayName("차단 관계인 사용자의 피드에는 댓글도 응원도 남길 수 없다")
    void commentOrLikeFeedOfBlockedUser() throws Exception {
        UUID feedId = saveBenchFeed(target);
        blockRepository.save(new Block(me, target));

        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + FeedFixture.COMMENT_CONTENT + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
    }

    @Test
    @DisplayName("나를 차단한 사용자는 팔로우할 수 없다")
    void followBlockingUser() throws Exception {
        blockRepository.save(new Block(target, me));

        mockMvc.perform(post("/api/v1/users/{userId}/followers", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("제삼자의 피드에서도 차단 관계인 작성자의 댓글에 좋아요를 남길 수 없다")
    void cannotLikeBlockedComment() throws Exception {
        UUID author = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(author, "박서준"));
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, target, FeedFixture.COMMENT_CONTENT))
                .getId();
        blockRepository.save(new Block(target, me));

        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("다른 사람 피드 상세에서 차단 관계인 사용자의 댓글이 빠진다")
    void getFeedDetailExcludesBlockedComments() throws Exception {
        // given
        UUID author = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(author, "박서준"));
        UUID feedId = saveBenchFeed(author);
        feedCommentRepository.save(new FeedComment(feedId, target, FeedFixture.COMMENT_CONTENT));
        UUID authorCommentId = feedCommentRepository
                .save(new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT))
                .getId();
        blockRepository.save(new Block(me, target));

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.comments.length()").value(1))
                .andExpect(jsonPath("$.feed.comments[0].id").value(authorCommentId.toString()));
    }

    @Test
    @DisplayName("사용자 검색과 추천 친구에서 서로 빠진다")
    void searchAndRecommendationExcludeBlocked() throws Exception {
        blockRepository.save(new Block(target, me));

        mockMvc.perform(get("/api/v1/users").param("nickname", "이주한").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(get("/api/v1/users/recommendations").header(HttpHeaders.AUTHORIZATION, bearer(target)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }
}
