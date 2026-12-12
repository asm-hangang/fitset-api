package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 커밋 멱등성")
class WorkoutIdempotencyAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("같은 clientId 로 다시 보내면 내용이 달라도 처음 저장한 기록을 201 로 돌려준다")
    void resendWithSameClientId() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId()).replace("62.5", "100.0")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(workoutId.toString()))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5));
        assertThat(workoutCount(userId)).isEqualTo(1);
    }

    @Test
    @DisplayName("다른 사용자가 같은 clientId 를 보내면 따로 저장한다")
    void commitWithSameClientIdByOtherUser() throws Exception {
        // given
        UUID clientId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID otherWorkoutId = commit(
                userProfileRepository
                        .save(UserProfileFixture.profile(UUID.randomUUID()))
                        .getUserId(),
                bodyWith(clientId, bench.getId()));

        // when
        UUID workoutId = commit(
                userProfileRepository
                        .save(UserProfileFixture.profile(UUID.randomUUID()))
                        .getUserId(),
                bodyWith(clientId, bench.getId()));

        // then
        assertThat(workoutId).isNotEqualTo(otherWorkoutId);
    }

    @Test
    @DisplayName("지운 기록의 clientId 면 409 WORKOUT_DELETED 를 응답한다")
    void resendClientIdOfDeletedWorkout() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKOUT_DELETED"));
        assertThat(workoutCount(userId)).isEqualTo(1);
    }

    @Test
    @DisplayName("수정해도 처음 보낸 clientId 로 알아본다")
    void resendAfterUpdate() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(UUID.randomUUID(), bench.getId())))
                .andExpect(status().isNoContent());

        // when
        UUID resentWorkoutId = commit(userId, bodyWith(clientId, bench.getId()));

        // then
        assertThat(resentWorkoutId).isEqualTo(workoutId);
    }

    @Test
    @DisplayName("같은 기록을 다시 보내도 피드는 하나다")
    void resendKeepsSingleFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        String body = commitBody(bench.getId());
        UUID workoutId = commit(userId, body);

        // when
        commit(userId, body);

        // then
        assertThat(feeds()).singleElement().satisfies(feed -> assertThat(feed.getWorkoutId())
                .isEqualTo(workoutId));
    }

    private String bodyWith(UUID clientId, UUID exerciseId) {
        return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
    }

    private long workoutCount(UUID userId) {
        em.flush();
        em.clear();
        return em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }
}
