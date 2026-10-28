package com.fitset.api.ranking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.Follow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class WorkoutDurationRankingApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID ownerId;
    private UUID otherId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        bench = saveBenchPress();
    }

    // 기간은 서버가 지금 시각에서 끊으므로, 기록도 지금 시각에 남겨야 이번 주에 든다. 한 번에 3600초.
    private void 방금_운동을_남긴다(UUID userId) {
        Instant now = Instant.now();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), now, now.plusSeconds(3600)));
    }

    @Nested
    class 사용자는_기간별_운동_시간_랭킹을_조회할_수_있다 {

        @Test
        void 지운_운동_기록은_랭킹에_잡히지_않는다() throws Exception {
            // given
            userProfileRepository.save(UserProfileFixture.profile(ownerId, "나"));
            Instant now = Instant.now();
            UUID workoutId = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId(), now, now.plusSeconds(3600))).getId();
            workoutRepository.getByIdAndDeletedAtIsNull(workoutId).delete();

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-duration")
                            .param("period", "WEEKLY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 운동_시간_합이_많은_순으로_준다() throws Exception {
            // given
            userProfileRepository.save(UserProfileFixture.profile(ownerId, "일등"));
            userProfileRepository.save(UserProfileFixture.profile(otherId, "이등"));
            방금_운동을_남긴다(ownerId);
            방금_운동을_남긴다(ownerId);
            방금_운동을_남긴다(otherId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-duration")
                            .param("period", "WEEKLY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].rank").value(1))
                    .andExpect(jsonPath("$.items[0].nickname").value("일등"))
                    .andExpect(jsonPath("$.items[0].duration").value(7200))
                    .andExpect(jsonPath("$.items[1].rank").value(2))
                    .andExpect(jsonPath("$.items[1].duration").value(3600))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 팔로잉_범위면_나와_내가_팔로우한_사람만_센다() throws Exception {
            // given
            UUID stranger = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(ownerId, "나"));
            userProfileRepository.save(UserProfileFixture.profile(otherId, "친구"));
            userProfileRepository.save(UserProfileFixture.profile(stranger, "모르는 사람"));
            followRepository.save(new Follow(ownerId, otherId));
            방금_운동을_남긴다(stranger);
            방금_운동을_남긴다(stranger);
            방금_운동을_남긴다(otherId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-duration")
                            .param("period", "WEEKLY")
                            .param("scope", "FOLLOWING")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].nickname").value("친구"));
        }

        @Test
        void 없는_범위면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/rankings/workout-duration")
                            .param("period", "WEEKLY")
                            .param("scope", "FRIENDS")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_기간별_운동_시간_내_순위를_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_내_순위() throws Exception {
            // given
            userProfileRepository.save(UserProfileFixture.profile(ownerId));
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(otherId);
            방금_운동을_남긴다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-duration/me")
                            .param("period", "WEEKLY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rank").value(2))
                    .andExpect(jsonPath("$.duration").value(3600))
                    .andExpect(jsonPath("$.participantCount").value(2));
        }

        @Test
        void 기간_안_기록이_없으면_200과_rank_null() throws Exception {
            // given
            userProfileRepository.save(UserProfileFixture.profile(ownerId));
            방금_운동을_남긴다(otherId);

            // when & then
            mockMvc.perform(get("/api/v1/rankings/workout-duration/me")
                            .param("period", "WEEKLY")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rank").value((Object) null))
                    .andExpect(jsonPath("$.duration").value(0))
                    .andExpect(jsonPath("$.participantCount").value(1));
        }
    }
}
