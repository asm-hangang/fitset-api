package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Routine;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("루틴 생성 멱등성")
class RoutineIdempotencyAcceptanceTest extends RoutineAcceptanceSupport {
    @Test
    @DisplayName("같은 clientId 로 다시 보내면 내용이 달라도 처음 만든 루틴 ID 를 201 로 돌려준다")
    void resendWithSameClientId() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));

        // when
        UUID resentRoutineId = commit(userId, bodyWith(clientId, bench.getId()).replace("새 루틴", "다른 루틴"));

        // then
        assertThat(resentRoutineId).isEqualTo(routineId);
        assertThat(routineCount(userId)).isEqualTo(1);
        assertThat(em.find(Routine.class, routineId).getName()).isEqualTo("새 루틴");
    }

    @Test
    @DisplayName("다른 사용자가 같은 clientId 를 보내면 따로 만든다")
    void createWithSameClientIdByOtherUser() throws Exception {
        // given
        UUID clientId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID otherRoutineId = commit(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

        // when
        UUID routineId = commit(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

        // then
        assertThat(routineId).isNotEqualTo(otherRoutineId);
    }

    @Test
    @DisplayName("지운 루틴의 clientId 면 409 ROUTINE_DELETED 를 응답한다")
    void resendClientIdOfDeletedRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROUTINE_DELETED"));
        assertThat(routineCount(userId)).isEqualTo(1);
    }

    @Test
    @DisplayName("수정해도 처음 보낸 clientId 로 알아본다")
    void resendAfterUpdate() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(UUID.randomUUID(), bench.getId())))
                .andExpect(status().isNoContent());

        // when
        UUID resentRoutineId = commit(userId, bodyWith(clientId, bench.getId()));

        // then
        assertThat(resentRoutineId).isEqualTo(routineId);
    }

    private String bodyWith(UUID clientId, UUID exerciseId) {
        return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
    }

    private long routineCount(UUID userId) {
        em.flush();
        em.clear();
        return em.createQuery("select count(t) from Routine t where t.userId = :userId", Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }
}
