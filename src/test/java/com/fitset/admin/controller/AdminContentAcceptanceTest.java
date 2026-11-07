package com.fitset.admin.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLike;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedLike;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.fixture.auth.AdminAccountFixture;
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
        mockMvc.perform(get("/api/v1/admin/feeds")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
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
    @DisplayName("최근 댓글을 조회하면 최신순으로 200과 작성자를 응답한다")
    void getComments() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT)).getId();

        // when & then
        mockMvc.perform(get("/api/v1/admin/comments")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(commentId.toString()))
                .andExpect(jsonPath("$.items[0].feedId").value(feedId.toString()))
                .andExpect(jsonPath("$.items[0].nickname").value("김진호"));
    }

    @Test
    @DisplayName("피드를 지우면 204 이고 댓글도 함께 지워진다")
    void deleteFeed() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT)).getId();
        feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), author));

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
        UUID commentId = feedCommentRepository.save(new FeedComment(feedId, viewer, FeedFixture.COMMENT_CONTENT)).getId();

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
