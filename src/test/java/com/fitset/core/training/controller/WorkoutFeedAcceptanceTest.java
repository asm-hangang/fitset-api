package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 피드 연동")
class WorkoutFeedAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("기록을 저장하면 요청한 한마디·공개 범위·무게 숨기기로 피드가 만들어진다")
    void commitCreatesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();

        // when
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        // then
        assertThat(feeds()).singleElement().satisfies(feed -> {
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getWorkoutId()).isEqualTo(workoutId);
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
        });
    }

    @Test
    @DisplayName("프로필이 없으면 404 PROFILE_NOT_FOUND 를 응답하고 기록도 남지 않는다")
    void commitWorkoutWithoutProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();

        // when
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));

        // then
        assertThat(em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                        .setParameter("userId", userId)
                        .getSingleResult())
                .isZero();
    }

    @Test
    @DisplayName("기록을 지우면 피드도 반응과 함께 지운다")
    void deleteWorkoutRemovesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));
        UUID feedId = feeds().getFirst().getId();
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, otherId, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedLikeRepository.save(new FeedLike(feedId, otherId));
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), userId));

        // when
        remove(userId, workoutId);

        // then
        assertThat(feeds()).isEmpty();
        assertThat(em.createQuery("select count(c) from FeedComment c where c.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
        assertThat(em.createQuery("select count(l) from FeedLike l where l.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
        assertThat(em.createQuery("select count(l) from FeedCommentLike l where l.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
    }
}
