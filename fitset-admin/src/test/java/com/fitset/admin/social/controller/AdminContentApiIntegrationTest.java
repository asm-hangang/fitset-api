package com.fitset.admin.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.auth.AdminAccountPersister;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedVisibility;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AdminContentApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID adminId;
    private UUID author;
    private UUID viewer;

    @BeforeEach
    void setUp() {
        adminId = AdminAccountPersister.persistAdmin(em);
        author = UserPersister.persistUser(em);
        viewer = UserPersister.persistUser(em);
        UserPersister.persistProfile(em, author, "이주한");
        UserPersister.persistProfile(em, viewer, "김진호");
    }

    @Nested
    class 관리자는_최근_피드를_조회할_수_있다 {

        @Test
        void 비공개_글까지_최신순으로_200과_작성자_및_반응_수() throws Exception {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            FeedPersister.persistBenchFeed(em, author, bench);
            UUID hiddenFeedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);
            FeedPersister.persistComment(em, hiddenFeedId, viewer);
            FeedPersister.persistLike(em, hiddenFeedId, viewer);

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
    }

    @Nested
    class 관리자는_최근_댓글을_조회할_수_있다 {

        @Test
        void 최신순으로_200과_작성자() throws Exception {
            // given
            UUID feedId = FeedPersister.persistBenchFeed(em, author);
            UUID commentId = FeedPersister.persistComment(em, feedId, viewer);

            // when & then
            mockMvc.perform(get("/api/v1/admin/comments")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(commentId.toString()))
                    .andExpect(jsonPath("$.items[0].feedId").value(feedId.toString()))
                    .andExpect(jsonPath("$.items[0].nickname").value("김진호"));
        }
    }

    @Nested
    class 관리자는_남의_글과_댓글을_지울_수_있다 {

        @Test
        void 피드를_지우면_204_댓글도_함께_지워진다() throws Exception {
            // given
            UUID feedId = FeedPersister.persistBenchFeed(em, author);
            UUID commentId = FeedPersister.persistComment(em, feedId, viewer);
            FeedPersister.persistCommentLike(em, commentId, author);

            // when
            mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(em.find(Feed.class, feedId)).isNull();
            assertThat(em.find(FeedComment.class, commentId)).isNull();
        }

        @Test
        void 댓글을_지우면_204() throws Exception {
            // given
            UUID feedId = FeedPersister.persistBenchFeed(em, author);
            UUID commentId = FeedPersister.persistComment(em, feedId, viewer);

            // when
            mockMvc.perform(delete("/api/v1/admin/comments/{commentId}", commentId)
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNoContent());

            // then
            assertThat(em.find(FeedComment.class, commentId)).isNull();
            assertThat(em.find(Feed.class, feedId)).isNotNull();
        }

        @Test
        void 없는_피드면_404_FEED_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }

        @Test
        void 앱_사용자_토큰이면_401_UNAUTHORIZED() throws Exception {
            // given
            UUID feedId = FeedPersister.persistBenchFeed(em, author);

            // when & then
            mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(status().isUnauthorized());
        }
    }
}
