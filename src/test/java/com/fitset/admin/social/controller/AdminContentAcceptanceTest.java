package com.fitset.admin.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 콘텐츠 관련 기능")
class AdminContentAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;
    private UUID author;
    private UUID viewer;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
        author = userRepository.save(UserFixture.userEntity()).getId();
        viewer = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(author, "이주한"));
        userProfileRepository.save(UserProfileFixture.profile(viewer, "김진호"));
    }

    @Test
    @DisplayName("최근 피드를 조회하면 비공개 글까지 최신순으로 200과 작성자 및 반응 수를 응답한다")
    void getFeeds() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        saveBenchFeed(author, bench);
        UUID hiddenFeedId = saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);
        feedCommentRepository.save(new FeedComment(hiddenFeedId, viewer, FeedFixture.COMMENT_CONTENT));
        feedLikeRepository.save(new FeedLike(hiddenFeedId, viewer));

        // when & then
        mockMvc.perform(get("/api/v1/admin/feeds").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(hiddenFeedId.toString()))
                .andExpect(jsonPath("$.items[0].nickname").value("이주한"))
                .andExpect(jsonPath("$.items[0].visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.items[0].likeCount").value(1))
                .andExpect(jsonPath("$.items[0].commentCount").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("작성자로 거르면 그 사람의 피드만 200 으로 응답한다")
    void getFeedsOfUser() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        UUID authorFeedId = saveBenchFeed(author, bench);
        saveBenchFeed(viewer, bench);

        // when & then
        mockMvc.perform(get("/api/v1/admin/feeds")
                        .param("userId", author.toString())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(authorFeedId.toString()));
    }

    @Test
    @DisplayName("최근 댓글을 조회하면 최신순으로 200과 작성자를 응답한다")
    void getComments() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT))
                .getId();

        // when & then
        mockMvc.perform(get("/api/v1/admin/comments").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(commentId.toString()))
                .andExpect(jsonPath("$.items[0].feedId").value(feedId.toString()))
                .andExpect(jsonPath("$.items[0].feedTitle").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.items[0].nickname").value("김진호"));
    }

    @Test
    @DisplayName("피드 상세를 조회하면 비공개 글도 200과 기록 내용·모든 댓글을 오래된 순으로 응답한다")
    void getFeed() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(author, bench, FeedVisibility.PRIVATE, true);
        UUID first = feedCommentRepository
                .save(new FeedComment(feedId, viewer, "첫 댓글"))
                .getId();
        feedCommentRepository.save(new FeedComment(feedId, author, "답글"));
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(first).orElseThrow(), author));
        feedLikeRepository.save(new FeedLike(feedId, viewer));

        // when & then
        mockMvc.perform(get("/api/v1/admin/feeds/{feedId}", feedId)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("이주한"))
                .andExpect(jsonPath("$.title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.hideWeight").value(true))
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.commentCount").value(2))
                .andExpect(jsonPath("$.workout.setCount").value(2))
                .andExpect(jsonPath("$.workout.exercises[0].name").value(ExerciseFixture.BENCH_PRESS_NAME))
                .andExpect(jsonPath("$.workout.exercises[0].sets[0].weight").value(60.0))
                .andExpect(jsonPath("$.comments[0].content").value("첫 댓글"))
                .andExpect(jsonPath("$.comments[0].nickname").value("김진호"))
                .andExpect(jsonPath("$.comments[0].likeCount").value(1))
                .andExpect(jsonPath("$.comments[1].nickname").value("이주한"));
    }

    @Test
    @DisplayName("없는 피드를 상세 조회하면 404 FEED_NOT_FOUND 를 응답한다")
    void getFeedNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/admin/feeds/{feedId}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
    }

    @Test
    @DisplayName("피드를 지우면 204 이고 댓글도 함께 지워진다")
    void deleteFeed() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), author));

        // when
        mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", feedId)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isNoContent());

        // then
        assertThat(em.find(Feed.class, feedId)).isNull();
        assertThat(em.find(FeedComment.class, commentId)).isNull();
    }

    @Test
    @DisplayName("댓글을 지우면 204 를 응답한다")
    void deleteComment() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT))
                .getId();

        // when
        mockMvc.perform(delete("/api/v1/admin/comments/{commentId}", commentId)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isNoContent());

        // then
        assertThat(em.find(FeedComment.class, commentId)).isNull();
        assertThat(em.find(Feed.class, feedId)).isNotNull();
    }

    @Test
    @DisplayName("앱 사용자 토큰이면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithUserToken() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);

        // when & then
        mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(status().isUnauthorized());
    }
}
