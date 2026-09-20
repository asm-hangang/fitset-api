package com.fitset.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.social.PostPersister;
import com.fitset.fixture.user.UserPersister;
import com.fitset.fixture.workout.WorkoutPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class SocialApiIntegrationTest extends ApiIntegrationTestSupport {

    private static final String POST_BODY = """
            { "content": "오늘 벤치 100kg 성공!", "workoutId": %s }""";
    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    private String postBody(UUID workoutId) {
        return POST_BODY.formatted(workoutId == null ? "null" : "\"" + workoutId + "\"");
    }

    @Nested
    class 사용자는_게시글을_올릴_수_있다 {

        @Test
        void 프로필이_있으면_201과_만들어진_식별자만_응답() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);

            // when & then
            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(null)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.postId").exists())
                    .andExpect(jsonPath("$.content").doesNotExist());
        }

        @Test
        void 본인_운동_기록을_붙일_수_있다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, userId, bench);

            // when & then
            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(workoutId)))
                    .andExpect(status().isCreated());
        }

        @Test
        void 타인의_운동_기록이면_403_WORKOUT_FORBIDDEN() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID othersWorkoutId = WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            // when & then
            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(othersWorkoutId)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_운동_기록이면_404_WORKOUT_NOT_FOUND() throws Exception {
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);

            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(null)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 본문이_비면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/posts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "content": "  " }"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/posts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(postBody(null)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_피드를_볼_수_있다 {

        @Test
        void 모든_사용자의_게시글을_최신순으로_작성자_정보와_함께_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            UserPersister.persistProfile(em, me, "나");
            UserPersister.persistProfile(em, other, "남");
            UUID olderId = PostPersister.persistPost(em, other, "먼저 쓴 글");
            UUID newerId = PostPersister.persistPost(em, me, "나중에 쓴 글");
            PostPersister.persistLike(em, olderId, me);
            PostPersister.persistLike(em, olderId, other);
            PostPersister.persistComment(em, olderId, me);

            // when & then
            mockMvc.perform(get("/api/v1/posts").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].id").value(newerId.toString()))
                    .andExpect(jsonPath("$.items[0].author.userId").value(me.toString()))
                    .andExpect(jsonPath("$.items[0].author.nickname").value("나"))
                    .andExpect(jsonPath("$.items[0].content").value("나중에 쓴 글"))
                    .andExpect(jsonPath("$.items[0].workoutId").value((Object) null))
                    .andExpect(jsonPath("$.items[0].likeCount").value(0))
                    .andExpect(jsonPath("$.items[0].commentCount").value(0))
                    .andExpect(jsonPath("$.items[0].likedByMe").value(false))
                    .andExpect(jsonPath("$.items[0].createdAt").exists())
                    .andExpect(jsonPath("$.items[1].id").value(olderId.toString()))
                    .andExpect(jsonPath("$.items[1].author.nickname").value("남"))
                    .andExpect(jsonPath("$.items[1].likeCount").value(2))
                    .andExpect(jsonPath("$.items[1].commentCount").value(1))
                    .andExpect(jsonPath("$.items[1].likedByMe").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 게시글이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/posts").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 페이지를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, author);
            PostPersister.persistPost(em, author, "글 1");
            PostPersister.persistPost(em, author, "글 2");
            PostPersister.persistPost(em, author, "글 3");

            // when & then
            mockMvc.perform(get("/api/v1/posts").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].content").value("글 3"))
                    .andExpect(jsonPath("$.items[1].content").value("글 2"))
                    .andExpect(jsonPath("$.hasNext").value(true));
            mockMvc.perform(get("/api/v1/posts").param("limit", "2").param("page", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].content").value("글 1"))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/posts").param("limit", "101")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_게시글_상세를_볼_수_있다 {

        @Test
        void 댓글을_작성자_정보와_함께_오래된_순으로_준다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "글쓴이");
            UserPersister.persistProfile(em, commenter, "댓글러");
            UUID postId = PostPersister.persistPost(em, owner);
            UUID firstCommentId = PostPersister.persistComment(em, postId, commenter);
            UUID secondCommentId = PostPersister.persistComment(em, postId, owner);
            PostPersister.persistLike(em, postId, commenter);

            // when & then
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(postId.toString()))
                    .andExpect(jsonPath("$.author.nickname").value("글쓴이"))
                    .andExpect(jsonPath("$.likeCount").value(1))
                    .andExpect(jsonPath("$.likedByMe").value(true))
                    .andExpect(jsonPath("$.comments.length()").value(2))
                    .andExpect(jsonPath("$.comments[0].id").value(firstCommentId.toString()))
                    .andExpect(jsonPath("$.comments[0].author.nickname").value("댓글러"))
                    .andExpect(jsonPath("$.comments[0].content").value("축하해요!"))
                    .andExpect(jsonPath("$.comments[1].id").value(secondCommentId.toString()))
                    .andExpect(jsonPath("$.comments[1].author.nickname").value("글쓴이"));
        }

        @Test
        void 존재하지_않는_게시글이면_404_POST_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/posts/{postId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_본인_게시글을_삭제할_수_있다 {

        @Test
        void 댓글과_좋아요가_있어도_함께_지워진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID postId = PostPersister.persistPost(em, owner);
            PostPersister.persistComment(em, postId, UUID.randomUUID());
            PostPersister.persistLike(em, postId, UUID.randomUUID());

            // when & then
            mockMvc.perform(delete("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void 타인의_게시글이면_403_POST_FORBIDDEN() throws Exception {
            UUID postId = PostPersister.persistPost(em, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("POST_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_게시글이면_404_POST_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/posts/{postId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_댓글을_달_수_있다 {

        @Test
        void 프로필이_있으면_201과_만들어진_식별자만_응답() throws Exception {
            // given
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, commenter);
            UUID postId = PostPersister.persistPost(em, UUID.randomUUID());

            // when & then
            mockMvc.perform(post("/api/v1/posts/{postId}/comments", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.commentId").exists());
        }

        @Test
        void 단_댓글은_상세로_다시_읽힌다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "글쓴이");
            UserPersister.persistProfile(em, commenter, "댓글러");
            UUID postId = PostPersister.persistPost(em, owner);
            mockMvc.perform(post("/api/v1/posts/{postId}/comments", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isCreated());

            // when & then
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.comments.length()").value(1))
                    .andExpect(jsonPath("$.comments[0].author.nickname").value("댓글러"))
                    .andExpect(jsonPath("$.comments[0].content").value("축하해요!"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID postId = PostPersister.persistPost(em, UUID.randomUUID());

            mockMvc.perform(post("/api/v1/posts/{postId}/comments", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 존재하지_않는_게시글이면_404_POST_NOT_FOUND() throws Exception {
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, commenter);

            mockMvc.perform(post("/api/v1/posts/{postId}/comments", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        }

        @Test
        void 본문이_비면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/posts/{postId}/comments", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "content": "" }"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 댓글_작성자가_지우면_204() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, commenter);
            UUID postId = PostPersister.persistPost(em, owner);
            UUID commentId = PostPersister.persistComment(em, postId, commenter);

            // when & then
            mockMvc.perform(delete("/api/v1/posts/{postId}/comments/{commentId}", postId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(jsonPath("$.comments.length()").value(0));
        }

        @Test
        void 게시글_작성자가_지워도_204() throws Exception {
            UUID owner = UUID.randomUUID();
            UUID postId = PostPersister.persistPost(em, owner);
            UUID commentId = PostPersister.persistComment(em, postId, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/posts/{postId}/comments/{commentId}", postId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 제3자면_403_COMMENT_FORBIDDEN() throws Exception {
            UUID postId = PostPersister.persistPost(em, UUID.randomUUID());
            UUID commentId = PostPersister.persistComment(em, postId, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/posts/{postId}/comments/{commentId}", postId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("COMMENT_FORBIDDEN"));
        }

        @Test
        void 다른_게시글의_댓글이면_404_COMMENT_NOT_FOUND() throws Exception {
            UUID owner = UUID.randomUUID();
            UUID postId = PostPersister.persistPost(em, owner);
            UUID otherPostId = PostPersister.persistPost(em, owner);
            UUID commentId = PostPersister.persistComment(em, otherPostId, owner);

            mockMvc.perform(delete("/api/v1/posts/{postId}/comments/{commentId}", postId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 누르면_204_이고_상세에_반영된다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UUID postId = PostPersister.persistPost(em, owner);

            // when & then
            mockMvc.perform(post("/api/v1/posts/{postId}/likes", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(1))
                    .andExpect(jsonPath("$.likedByMe").value(true));
        }

        @Test
        void 두_번_눌러도_하나만_남는다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UUID postId = PostPersister.persistPost(em, owner);
            PostPersister.persistLike(em, postId, me);

            // when & then
            mockMvc.perform(post("/api/v1/posts/{postId}/likes", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(1));
        }

        @Test
        void 취소하면_204_이고_상세에서_사라진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UUID postId = PostPersister.persistPost(em, owner);
            PostPersister.persistLike(em, postId, me);

            // when & then
            mockMvc.perform(delete("/api/v1/posts/{postId}/likes", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/posts/{postId}", postId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(0))
                    .andExpect(jsonPath("$.likedByMe").value(false));
        }

        @Test
        void 존재하지_않는_게시글이면_404_POST_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/posts/{postId}/likes", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        }
    }
}
