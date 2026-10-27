package com.fitset.api.ranking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.workout.WorkoutPersister;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FollowPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

class WorkoutVolumeRankingApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID ownerId;
    private UUID otherId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    // 기간은 서버가 지금 시각에서 끊으므로, 기록도 지금 시각에 남겨야 이번 주에 든다.
    private void 방금_운동을_남긴다(UUID userId) {
        Instant now = Instant.now();
        WorkoutPersister.persistBenchWorkoutAt(em, userId, null, bench, now, now.plusSeconds(3600));
    }

    private ResultActions 랭킹을_조회한다() throws Exception {
        return mockMvc.perform(get("/api/v1/rankings/workout-volume")
                .param("period", "WEEKLY")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
    }

    private ResultActions 내_순위를_조회한다() throws Exception {
        return mockMvc.perform(get("/api/v1/rankings/workout-volume/me")
                .param("period", "WEEKLY")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
    }

    @Nested
    class 사용자는_기간별_볼륨_랭킹을_조회할_수_있다 {

        @Test
        void 지운_운동_기록은_랭킹에_잡히지_않는다() throws Exception {
            // given
            UserPersister.persistProfile(em, ownerId, "나");
            Instant now = Instant.now();
            UUID workoutId = WorkoutPersister.persistBenchWorkoutAt(
                    em, ownerId, null, bench, now, now.plusSeconds(3600));
            WorkoutPersister.deleteWorkout(em, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-volume")
                            .param("period", "WEEKLY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 조회에_성공하면_200과_순위_목록() throws Exception {
            UserPersister.persistProfile(em, ownerId, "일등");
            UserPersister.persistProfile(em, otherId, "이등");
            방금_운동을_남긴다(ownerId);
            방금_운동을_남긴다(ownerId);
            방금_운동을_남긴다(otherId);

            랭킹을_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].rank").value(1))
                    .andExpect(jsonPath("$.items[0].nickname").value("일등"))
                    .andExpect(jsonPath("$.items[0].volume").value(2160.00))
                    .andExpect(jsonPath("$.items[1].rank").value(2))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 기록이_없으면_200과_빈_목록() throws Exception {
            랭킹을_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 토큰이_없으면_401() throws Exception {
            mockMvc.perform(get("/api/v1/rankings/workout-volume").param("period", "WEEKLY"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void 없는_기간이면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/rankings/workout-volume")
                            .param("period", "DAILY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_기간별_볼륨_내_순위를_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_내_순위() throws Exception {
            UserPersister.persistProfile(em, ownerId);
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(ownerId);

            내_순위를_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rank").value(2))
                    .andExpect(jsonPath("$.volume").value(1080.00))
                    .andExpect(jsonPath("$.participantCount").value(2));
        }

        @Test
        void 기간_안_기록이_없으면_200과_rank_null() throws Exception {
            UserPersister.persistProfile(em, ownerId);
            방금_운동을_남긴다(otherId);

            내_순위를_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rank").value((Object) null))
                    .andExpect(jsonPath("$.volume").value(0.00))
                    .andExpect(jsonPath("$.participantCount").value(1));
        }
    }

    @Nested
    class 사용자는_팔로잉_범위로_볼륨_랭킹을_볼_수_있다 {

        @Test
        void 나와_내가_팔로우한_사람만_순위를_매긴다() throws Exception {
            // given
            UUID stranger = UUID.randomUUID();
            UserPersister.persistProfile(em, ownerId, "나");
            UserPersister.persistProfile(em, otherId, "친구");
            UserPersister.persistProfile(em, stranger, "모르는 사람");
            FollowPersister.persistFollow(em, ownerId, otherId);
            방금_운동을_남긴다(stranger);
            방금_운동을_남긴다(stranger);
            방금_운동을_남긴다(stranger);
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-volume")
                            .param("period", "WEEKLY")
                            .param("scope", "FOLLOWING")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].nickname").value("친구"))
                    .andExpect(jsonPath("$.items[1].nickname").value("나"));
            mockMvc.perform(get("/api/v1/rankings/workout-volume/me")
                            .param("period", "WEEKLY")
                            .param("scope", "FOLLOWING")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rank").value(2))
                    .andExpect(jsonPath("$.participantCount").value(2));
        }
    }
}
