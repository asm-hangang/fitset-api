package com.fitset.exercise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.support.IntegrationTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseApiIntegrationTest extends IntegrationTest {

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_주요_보조_근육이_분리된_목록_응답() throws Exception {
            Muscle 가슴 = Muscle.create("가슴", "https://cdn.fitset.app/muscles/chest.webp");
            Muscle 삼두 = Muscle.create("삼두", "https://cdn.fitset.app/muscles/triceps.webp");
            em.persist(가슴);
            em.persist(삼두);
            Exercise exercise = Exercise.create(
                    "바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE,
                    "https://cdn.fitset.app/exercises/barbell-bench-press.webp",
                    "https://cdn.fitset.app/exercises/barbell-bench-press.mp4");
            exercise.addMuscle(가슴, MuscleRole.PRIMARY);
            exercise.addMuscle(삼두, MuscleRole.SECONDARY);
            em.persist(exercise);

            mockMvc.perform(get("/api/v1/exercises"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.exercises").isArray())
                    .andExpect(jsonPath("$.data.exercises[0].name").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.exercises[0].slug").value("barbell-bench-press"))
                    .andExpect(jsonPath("$.data.exercises[0].difficulty").value("intermediate"))
                    .andExpect(jsonPath("$.data.exercises[0].primaryMuscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.data.exercises[0].primaryMuscles[0].thumbnailUrl").doesNotExist())
                    .andExpect(jsonPath("$.data.exercises[0].secondaryMuscles[0].name").value("삼두"))
                    .andExpect(jsonPath("$.data.exercises[0].thumbnailUrl")
                            .value("https://cdn.fitset.app/exercises/barbell-bench-press.webp"))
                    .andExpect(jsonPath("$.data.exercises[0].videoUrl")
                            .value("https://cdn.fitset.app/exercises/barbell-bench-press.mp4"));
        }
    }
}
