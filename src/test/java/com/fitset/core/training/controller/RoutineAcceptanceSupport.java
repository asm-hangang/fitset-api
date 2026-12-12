package com.fitset.core.training.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.AcceptanceTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

abstract class RoutineAcceptanceSupport extends AcceptanceTestSupport {
    UUID commit(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.routineId"));
    }

    String commitBody(UUID exerciseId) {
        return """
                {
                  "clientId": "%s",
                  "name": "새 루틴",
                  "isAiGenerated": false,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "defaultWeight": 60.0, "targetReps": 10, "targetDuration": null }
                      ]
                    }
                  ]
                }"""
                .formatted(UUID.randomUUID(), exerciseId);
    }

    void remove(UUID ownerId, UUID routineId) throws Exception {
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    void replace(UUID ownerId, UUID routineId, Exercise exercise) throws Exception {
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exercise.getId())))
                .andExpect(status().isNoContent());
    }
}
