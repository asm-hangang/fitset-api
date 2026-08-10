package com.fitset.integration.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.exercise.domain.Muscle;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.user.BodyWeightLogFixture;
import com.fitset.fixture.user.UserAvoidedMuscleFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import jakarta.persistence.EntityManager;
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
}
