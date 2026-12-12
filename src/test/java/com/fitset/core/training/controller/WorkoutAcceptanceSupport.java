package com.fitset.core.training.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.core.training.domain.Workout;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

abstract class WorkoutAcceptanceSupport extends AcceptanceTestSupport {
    UUID commit(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    String commitBody(UUID exerciseId) {
        return commitBody(null, exerciseId);
    }

    String commitBody(UUID routineId, UUID exerciseId) {
        return """
                {
                  "clientId": "%s",
                  "routineId": %s,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 }
                      ]
                    }
                  ],
                  "feed": { "content": "오운완", "visibility": "PRIVATE", "hideWeight": true }
                }"""
                .formatted(UUID.randomUUID(), routineId == null ? "null" : "\"" + routineId + "\"", exerciseId);
    }

    List<Feed> feeds() {
        em.flush();
        em.clear();
        return em.createQuery("select f from Feed f", Feed.class).getResultList();
    }

    void remove(UUID ownerId, UUID workoutId) throws Exception {
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    Instant updatedAtOf(UUID workoutId) {
        em.flush();
        em.clear();
        return em.find(Workout.class, workoutId).getUpdatedAt();
    }

    void replace(UUID ownerId, UUID workoutId, Exercise exercise) throws Exception {
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exercise.getId())))
                .andExpect(status().isNoContent());
    }
}
