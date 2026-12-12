package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.Collections;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 심박수와 공개 범위")
class WorkoutHeartRateAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("심박 요약을 보내면 상세에 그대로 돌아온다")
    void commitWithHeartRate() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(heartRateBody(bench.getId(), bars(39) + ", null", "0, 600, 1800, 900, 300", "false")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.heartRate.averageBpm").value(135))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(190))
                .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                .andExpect(jsonPath("$.heartRate.bars[0].min").value(120))
                .andExpect(jsonPath("$.heartRate.bars[0].max").value(150))
                .andExpect(jsonPath("$.heartRate.bars[39]").value(nullValue()))
                .andExpect(jsonPath("$.heartRate.zoneSeconds[2]").value(1800))
                .andExpect(jsonPath("$.feed.hideHeartRate").value(false));
    }

    @Test
    @DisplayName("심박 숨기기를 비우면 기본으로 숨긴다")
    void hideHeartRateDefaultsToTrue() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        String body = heartRateBody(bench.getId(), bars(40), "0, 600, 1800, 900, 300", "false")
                .replace(", \"hideHeartRate\": false", "");

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.heartRate.averageBpm").value(135));
    }

    @Test
    @DisplayName("심박을 숨긴 글은 작성자가 아니면 heartRate 가 null 이다")
    void heartRateHiddenFromOthers() throws Exception {
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, true);

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.heartRate").value(nullValue()));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(WorkoutFixture.MAX_BPM));
    }

    @Test
    @DisplayName("숨기지 않은 글은 다른 사용자에게 최대 심박 없이 보인다")
    void heartRateShownWithoutMaxToOthers() throws Exception {
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, false);

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(false))
                .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(nullValue()))
                .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                .andExpect(jsonPath("$.heartRate.zoneSeconds.length()").value(5));
    }

    @Test
    @DisplayName("기록을 지우면 심박 요약은 바로 지워진다")
    void deleteWorkoutRemovesHeartRate() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, true);

        // when
        remove(ownerId, workoutId);

        // then
        em.flush();
        em.clear();
        assertThat(em.find(Workout.class, workoutId).getDeletedAt()).isNotNull();
        assertThat(em.createQuery("select count(h) from WorkoutHeartRate h where h.workout.id = :workoutId", Long.class)
                        .setParameter("workoutId", workoutId)
                        .getSingleResult())
                .isZero();
    }

    private String bars(int count) {
        return String.join(", ", Collections.nCopies(count, "{ \"min\": 120, \"max\": 150 }"));
    }

    private String heartRateBody(UUID exerciseId, String bars, String zoneSeconds, String hideHeartRate) {
        return """
                {
                  "clientId": "%s",
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    { "exerciseId": "%s", "sets": [ { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 } ] }
                  ],
                  "heartRate": {
                    "averageBpm": 135,
                    "maxBpm": 190,
                    "bars": [%s],
                    "zoneSeconds": [%s]
                  },
                  "feed": { "content": null, "visibility": "PUBLIC", "hideWeight": false, "hideHeartRate": %s }
                }"""
                .formatted(UUID.randomUUID(), exerciseId, bars, zoneSeconds, hideHeartRate);
    }
}
