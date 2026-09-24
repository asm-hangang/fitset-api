package com.fitset.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.user.UserPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class FavoriteExerciseApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_종목을_즐겨찾기할_수_있다 {

        @Test
        void 추가하면_204_이고_목록에_최근_추가한_순으로_보인다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Exercise squat = ExercisePersister.persistSquat(em, bench.getEquipmentId());

            // when
            mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", squat.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/users/me/favorite-exercises")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].exerciseId").value(squat.getId().toString()))
                    .andExpect(jsonPath("$.items[0].name").value(squat.getName()))
                    .andExpect(jsonPath("$.items[0].favoritedAt").exists())
                    .andExpect(jsonPath("$.items[1].exerciseId").value(bench.getId().toString()));
        }

        @Test
        void 두_번_추가해도_하나만_남는다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UserPersister.persistFavoriteExercise(em, me, bench.getId());

            // when & then
            mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/users/me/favorite-exercises")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items.length()").value(1));
        }

        @Test
        void 존재하지_않는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_즐겨찾기를_해제할_수_있다 {

        @Test
        void 해제하면_204_이고_목록에서_사라진다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UserPersister.persistFavoriteExercise(em, me, bench.getId());

            // when & then
            mockMvc.perform(delete("/api/v1/users/me/favorite-exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/users/me/favorite-exercises")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 즐겨찾기하지_않은_종목이어도_204() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(delete("/api/v1/users/me/favorite-exercises/{exerciseId}", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 존재하지_않는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/users/me/favorite-exercises/{exerciseId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_즐겨찾기한_종목을_조회할_수_있다 {

        @Test
        void 타인의_즐겨찾기는_보이지_않고_빈_배열() throws Exception {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UserPersister.persistFavoriteExercise(em, UUID.randomUUID(), bench.getId());

            // when & then
            mockMvc.perform(get("/api/v1/users/me/favorite-exercises")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }
    }
}
