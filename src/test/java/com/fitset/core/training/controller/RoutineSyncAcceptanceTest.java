package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Routine;
import com.fitset.fixture.training.RoutineFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("루틴 동기화")
class RoutineSyncAcceptanceTest extends RoutineAcceptanceSupport {
    @Test
    @DisplayName("updatedSince 를 주면 그 뒤에 바뀐 루틴만 수정 시각 오름차순으로 준다")
    void syncRoutinesUpdatedSince() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID first = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        UUID second = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        Instant since = updatedAtOf(routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId());
        replace(ownerId, second, bench);
        replace(ownerId, first, bench);

        // when & then
        mockMvc.perform(get("/api/v1/routines")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains(second.toString(), first.toString())));
    }

    @Test
    @DisplayName("이름이 같고 종목만 바꿔도 바뀐 루틴으로 잡힌다")
    void syncDetectsExerciseOnlyChange() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.templateEntity(ownerId, bench.getId(), "새 루틴"))
                .getId();
        Instant since = updatedAtOf(routineId);

        // when
        replace(ownerId, routineId, bench);

        // then
        assertThat(updatedAtOf(routineId)).isAfter(since);
    }

    @Test
    @DisplayName("updatedSince 를 주면 지운 루틴도 삭제 시각과 함께 온다")
    void syncIncludesDeletedRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        Instant since = updatedAtOf(routineId);
        remove(ownerId, routineId);

        // when & then
        mockMvc.perform(get("/api/v1/routines")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(routineId.toString()))
                .andExpect(jsonPath("$.items[0].deletedAt").isNotEmpty());
    }

    private Instant updatedAtOf(UUID routineId) {
        em.flush();
        em.clear();
        return em.find(Routine.class, routineId).getUpdatedAt();
    }
}
