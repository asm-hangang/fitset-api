package com.fitset.core.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("피드와 운동 기록 연동")
class FeedWorkoutAcceptanceTest extends FeedAcceptanceSupport {
    @Test
    @DisplayName("피드 목록의 workoutId 로 기록과 피드를 함께 받는다")
    void getWorkoutWithFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId, "헬창러"));
        UUID feedId = saveBenchFeed(userId);
        String workoutId = JsonPath.read(
                mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                        .andExpect(jsonPath("$.items[0].id").value(feedId.toString()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8),
                "$.items[0].workoutId");

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startedAt").value("2026-07-03T09:00:00Z"))
                .andExpect(jsonPath("$.activeDuration").value(3600))
                .andExpect(jsonPath("$.exercises.length()").value(1))
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0))
                .andExpect(jsonPath("$.feed.id").value(feedId.toString()))
                .andExpect(jsonPath("$.feed.author.nickname").value("헬창러"))
                .andExpect(jsonPath("$.feed.title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.feed.primaryMuscles.length()").value(1))
                .andExpect(jsonPath("$.feed.primaryMuscles[0].name").value("가슴"))
                .andExpect(jsonPath("$.feed.primaryMuscles[0].muscleId").exists())
                .andExpect(jsonPath("$.feed.secondaryMuscles[0].name").value("삼두"))
                .andExpect(jsonPath("$.feed.likeCount").value(0))
                .andExpect(jsonPath("$.feed.likedByMe").value(false))
                .andExpect(jsonPath("$.feed.comments.length()").value(0));
    }

    @Test
    @DisplayName("v2 기록 상세의 feedId 로 피드 글과 댓글을 따로 받는다")
    void getPostFromWorkoutFeedAndComments() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID commenter = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author, "헬창러"));
        userProfileRepository.save(UserProfileFixture.profile(commenter, "득근왕"));
        UUID feedId = saveBenchFeed(author);
        feedCommentRepository.save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT));

        // when & then
        mockMvc.perform(get("/api/v2/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2))
                .andExpect(jsonPath("$.feedId").value(feedId.toString()))
                .andExpect(jsonPath("$.feed").doesNotExist());
        mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId).header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(feedId.toString()))
                .andExpect(jsonPath("$.workoutId").value(workoutIdOf(feedId).toString()))
                .andExpect(jsonPath("$.author.nickname").value("헬창러"))
                .andExpect(jsonPath("$.title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.primaryMuscles[0].name").value("가슴"))
                .andExpect(jsonPath("$.likedByMe").value(false));
        mockMvc.perform(get("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].author.nickname").value("득근왕"))
                .andExpect(jsonPath("$.items[0].content").value(FeedFixture.COMMENT_CONTENT));
    }

    @Test
    @DisplayName("다른 사람의 공개 피드면 칼로리와 최고 기록을 작성자 기준으로 본다")
    void getWorkoutOfOtherUserUsesAuthorStats() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID viewer = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author));
        userProfileRepository.save(UserProfileFixture.profile(viewer));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(author, "70.0", "2026-07-01T00:00:00Z"));
        UUID feedId = saveBenchFeed(author);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(245))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.feed.likedByMe").value(false));
    }

    @Test
    @DisplayName("기록을 수정하면 피드에도 반영된다")
    void updateWorkoutReflectsFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(userId, bench);

        // when
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "startedAt": "2026-07-03T09:00:00Z",
                                  "endedAt": "2026-07-03T10:05:00Z",
                                  "activeDuration": 1800,
                                  "exercises": [
                                    { "exerciseId": "%s", "sets": [ { "weight": 80, "reps": 5 } ] }
                                  ]
                                }"""
                                        .formatted(bench.getId())))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].activeDuration").value(1800))
                .andExpect(jsonPath("$.items[0].setCount").value(1))
                .andExpect(jsonPath("$.items[0].totalVolume").value(400.0))
                .andExpect(jsonPath("$.items[0].maxWeight").value(80.0));
    }

    @Test
    @DisplayName("기록을 지우면 피드도 사라진다")
    void deleteWorkoutRemovesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        UUID feedId = saveBenchFeed(userId);
        UUID workoutId = workoutIdOf(feedId);

        // when
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
    }

    @Test
    @DisplayName("기록을 저장할 때 고른 공개 범위와 무게 숨기기가 그대로 읽힌다")
    void getWorkoutKeepsVisibilityAndHideWeight() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(me, bench, FeedVisibility.PRIVATE, true);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.feed.hideWeight").value(true))
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
    }
}
