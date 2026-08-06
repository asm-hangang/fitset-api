package com.fitset.integration.internal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.user.BodyWeightLogFixture;
import com.fitset.fixture.user.UserAvoidedMuscleFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class InternalUserApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    EntityManager em;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private Instant daysAgo(int days) {
        return Instant.now().minus(days, ChronoUnit.DAYS);
    }

    @Nested
    class AI_서버는_추천에_쓸_유저_프로필을_조회할_수_있다 {

        @Test
        void 프로필이_있으면_200과_추천용_필드() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            UserProfileFixture.persistProfile(em, userId);
            BodyWeightLogFixture.persistLog(em, userId, "74.80", "2026-06-01T00:00:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-20T00:00:00Z");

            mockMvc.perform(get("/internal/users/{userId}/profile", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.heightCm").value(175.5))
                    .andExpect(jsonPath("$.data.weightKg").value(72.40))
                    .andExpect(jsonPath("$.data.gender").value("MALE"))
                    .andExpect(jsonPath("$.data.birthDate").value("1998-03-21"))
                    .andExpect(jsonPath("$.data.goal").value("HYPERTROPHY"))
                    .andExpect(jsonPath("$.data.level").value("INTERMEDIATE"))
                    .andExpect(jsonPath("$.data.avoidBodyParts.length()").value(0));
        }

        @Test
        void 기피_부위는_근육_slug_배열로_나간다() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            UserProfileFixture.persistProfile(em, userId);
            ExerciseFixture.persistBenchPress(em);
            Muscle chest = em.createQuery("select m from Muscle m where m.slug = 'chest'", Muscle.class)
                    .getSingleResult();
            UserAvoidedMuscleFixture.persistAvoided(em, userId, chest);

            mockMvc.perform(get("/internal/users/{userId}/profile", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.avoidBodyParts[0]").value("chest"));
        }

        @Test
        void 체중_기록이_없으면_weightKg가_null() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            UserProfileFixture.persistProfile(em, userId);

            mockMvc.perform(get("/internal/users/{userId}/profile", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.weightKg").doesNotExist());
        }

        @Test
        void 존재하지_않는_userId면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/internal/users/{userId}/profile", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 온보딩_전이라_프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/profile", userId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("PROFILE_NOT_FOUND"));
        }
    }

    @Nested
    class AI_서버는_최근_운동_기록을_원본으로_조회할_수_있다 {

        @Test
        void 기본_14일이면_그_안의_세션만_트리로_반환() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            Exercise bench = ExerciseFixture.persistBenchPress(em);
            WorkoutFixture.persistBenchWorkoutAt(em, userId, null, bench, daysAgo(3), daysAgo(3).plusSeconds(3600));
            WorkoutFixture.persistBenchWorkoutAt(em, userId, null, bench, daysAgo(30), daysAgo(30).plusSeconds(3600));

            mockMvc.perform(get("/internal/users/{userId}/workouts", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].slug").value("barbell-bench-press"))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].sets.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].sets[0].weight").value(60.00))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].sets[0].durationSeconds").value(45))
                    .andExpect(jsonPath("$.data.items[0].exercises[0].sets[0].restSeconds").value(90));
        }

        @Test
        void days를_늘리면_더_과거_세션까지_포함된다() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            Exercise bench = ExerciseFixture.persistBenchPress(em);
            WorkoutFixture.persistBenchWorkoutAt(em, userId, null, bench, daysAgo(3), daysAgo(3).plusSeconds(3600));
            WorkoutFixture.persistBenchWorkoutAt(em, userId, null, bench, daysAgo(30), daysAgo(30).plusSeconds(3600));

            mockMvc.perform(get("/internal/users/{userId}/workouts", userId).param("days", "60"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(2));
        }

        @Test
        void 기록이_없으면_200과_빈_목록() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/workouts", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void days가_상한을_넘으면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/workouts", userId).param("days", "91"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class AI_서버는_체중_추이를_조회할_수_있다 {

        @Test
        void 기간_내_측정을_시각_오름차순으로_반환() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            BodyWeightLogFixture.persistLog(em, userId, "74.80", "2026-05-02T00:00:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-20T00:00:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "73.50", "2026-06-01T00:00:00Z");

            mockMvc.perform(get("/internal/users/{userId}/body-weights", userId)
                            .param("from", "2026-05-01")
                            .param("to", "2026-07-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(3))
                    .andExpect(jsonPath("$.data.items[0].weightKg").value(74.80))
                    .andExpect(jsonPath("$.data.items[1].weightKg").value(73.50))
                    .andExpect(jsonPath("$.data.items[2].weightKg").value(72.40));
        }

        @Test
        void to_당일_측정도_포함된다() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-20T15:00:00Z");

            mockMvc.perform(get("/internal/users/{userId}/body-weights", userId)
                            .param("from", "2026-07-20")
                            .param("to", "2026-07-20"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1));
        }

        @Test
        void from이_to보다_늦으면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/body-weights", userId)
                            .param("from", "2026-07-31")
                            .param("to", "2026-07-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void limit이_상한을_넘으면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/body-weights", userId).param("limit", "1001"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void limit을_넘기면_최신순으로_잘라낸다() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            BodyWeightLogFixture.persistLog(em, userId, "74.80", "2026-05-02T00:00:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "73.50", "2026-06-01T00:00:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-20T00:00:00Z");

            mockMvc.perform(get("/internal/users/{userId}/body-weights", userId)
                            .param("from", "2026-05-01")
                            .param("to", "2026-07-31")
                            .param("limit", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].weightKg").value(73.50))
                    .andExpect(jsonPath("$.data.items[1].weightKg").value(72.40));
        }
    }

    @Nested
    class AI_서버는_종목별_수행_세트를_조회할_수_있다 {

        @Test
        void 세션_중첩_없이_평탄한_세트_목록을_반환() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            Exercise bench = ExerciseFixture.persistBenchPress(em);
            WorkoutFixture.persistBenchWorkoutAt(
                    em, userId, null, bench,
                    Instant.parse("2026-06-02T09:00:00Z"), Instant.parse("2026-06-02T10:00:00Z"));

            mockMvc.perform(get("/internal/users/{userId}/exercises/{slug}/sets", userId, "barbell-bench-press")
                            .param("from", "2026-06-01")
                            .param("to", "2026-06-30"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].performedAt").value("2026-06-02T09:00:00Z"))
                    .andExpect(jsonPath("$.data.items[0].orderIndex").value(0))
                    .andExpect(jsonPath("$.data.items[0].reps").value(10))
                    .andExpect(jsonPath("$.data.items[1].orderIndex").value(1))
                    .andExpect(jsonPath("$.data.items[1].reps").value(8))
                    .andExpect(jsonPath("$.data.items[0].workoutId").exists());
        }

        @Test
        void 존재하지_않는_slug면_404_EXERCISE_NOT_FOUND() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/exercises/{slug}/sets", userId, "unknown-exercise"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void 종목은_있고_기록이_0건이면_200과_빈_목록() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            ExerciseFixture.persistBenchPress(em);

            mockMvc.perform(get("/internal/users/{userId}/exercises/{slug}/sets", userId, "barbell-bench-press"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }
    }

    @Nested
    class AI_서버는_세션_요약_목록을_조회할_수_있다 {

        @Test
        void 종목_세트_없이_메타와_개수만_반환() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            Exercise bench = ExerciseFixture.persistBenchPress(em);
            WorkoutFixture.persistBenchWorkoutAt(
                    em, userId, null, bench,
                    Instant.parse("2026-07-20T09:00:00Z"), Instant.parse("2026-07-20T10:05:00Z"));

            mockMvc.perform(get("/internal/users/{userId}/workout-sessions", userId)
                            .param("from", "2026-07-01")
                            .param("to", "2026-07-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-20T09:00:00Z"))
                    .andExpect(jsonPath("$.data.items[0].activeDurationSeconds").value(3600))
                    .andExpect(jsonPath("$.data.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.data.items[0].setCount").value(2))
                    .andExpect(jsonPath("$.data.items[0].exercises").doesNotExist());
        }

        @Test
        void 루틴으로_시작한_세션이면_routineId가_담긴다() throws Exception {
            UUID userId = UserFixture.persistUser(em);
            Exercise bench = ExerciseFixture.persistBenchPress(em);
            UUID routineId = UUID.randomUUID();
            WorkoutFixture.persistBenchWorkoutAt(
                    em, userId, routineId, bench,
                    Instant.parse("2026-07-20T09:00:00Z"), Instant.parse("2026-07-20T10:05:00Z"));

            mockMvc.perform(get("/internal/users/{userId}/workout-sessions", userId)
                            .param("from", "2026-07-01")
                            .param("to", "2026-07-31"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items[0].routineId").value(routineId.toString()));
        }

        @Test
        void 세션이_없으면_200과_빈_목록() throws Exception {
            UUID userId = UserFixture.persistUser(em);

            mockMvc.perform(get("/internal/users/{userId}/workout-sessions", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }
    }
}
