package com.fitset.core.training.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 개인 최고 기록")
class WorkoutPersonalRecordAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("지운 운동 기록은 새 기록의 최고 기록 비교에서 빠진다")
    void personalRecordExcludesDeletedWorkout() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID heavier = commit(ownerId, commitBody(bench.getId()).replace("62.5", "100.0"));
        remove(ownerId, heavier);

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("커밋 응답의 세트에 이번에 갈아치운 기록이 표시된다")
    void commitMarksPersonalRecord() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(83.33));
    }

    @Test
    @DisplayName("지난 기록을 넘지 못하면 최고 기록 표시가 붙지 않는다")
    void noPersonalRecordWhenNotExceeded() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(
                        post("/api/v1/workouts")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 80.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
    }

    @Test
    @DisplayName("같은 기록을 다시 세워도 신기록은 아니다")
    void noPersonalRecordWhenEqual() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        String sameSet = """
                { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""";
        commit(userId, recordBody(bench.getId(), sameSet));

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordBody(bench.getId(), sameSet)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
    }

    @Test
    @DisplayName("맨몸 종목은 중량 없이 기록해도 그대로 돌아온다")
    void commitBodyweightExerciseWithoutWeight() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        Exercise pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
        UUID workoutId =
                commit(userId, recordBody(pullUp.getId(), """
                        { "reps": 15, "rest": 90 }"""));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(15))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].duration").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("상세에서 최고 기록인 세트에 표시가 붙는다")
    void detailMarksPersonalRecordSet() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 60.0, "reps": 10, "duration": 0, "rest": 90 },
                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false))
                .andExpect(jsonPath("$.exercises[0].sets[1].personalRecord").value(true));
    }

    @Test
    @DisplayName("최고 기록을 쥔 운동을 지우면 같은 기록이 다시 신기록이 된다")
    void personalRecordAfterDeletingRecordHolder() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("동점인 운동의 세트를 다시 저장해도 최초 기록을 유지한다")
    void keepsFirstRecordAfterEditing() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        UUID exerciseId = saveBenchPress().getId();
        UUID first = commit(userId, commitBody(exerciseId));
        commit(userId, commitBody(exerciseId));
        mockMvc.perform(put("/api/v1/workouts/{id}", first)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exerciseId)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{id}", first).header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("기록을 낮춰 수정하면 최고 기록도 따라 내려간다")
    void personalRecordFollowsLoweredUpdate() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 120.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(
                        put("/api/v1/workouts/{workoutId}", workoutId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 90.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        post("/api/v1/workouts")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(116.67));
    }

    private String recordBody(UUID exerciseId, String sets) {
        return """
                {
                  "clientId": "%s",
                  "routineId": null,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [ { "exerciseId": "%s", "sets": [ %s ] } ],
                  "feed": { "visibility": "PUBLIC" }
                }"""
                .formatted(UUID.randomUUID(), exerciseId, sets);
    }
}
