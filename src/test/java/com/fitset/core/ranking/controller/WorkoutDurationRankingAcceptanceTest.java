package com.fitset.core.ranking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("운동 시간 랭킹 관련 기능")
class WorkoutDurationRankingAcceptanceTest extends AcceptanceTestSupport {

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
    private void saveWorkoutJustNow(UUID userId) {
        Instant now = Instant.now();
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), now.minusSeconds(3600), now));
    }

    @Test
    @DisplayName("지운 운동 기록은 랭킹에 잡히지 않는다")
    void rankingExcludesDeletedWorkout() throws Exception {
        // given
        userProfileRepository.save(UserProfileFixture.profile(ownerId, "본인"));
        Instant now = Instant.now();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId(), now.minusSeconds(3600), now))
                .getId();
        workoutRepository.findByIdAndDeletedAtIsNull(workoutId).orElseThrow().deleteBy(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/rankings/workout-duration")
                        .param("period", "WEEKLY")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("운동 시간 랭킹을 조회하면 운동 시간 합이 많은 순으로 준다")
    void getRanking() throws Exception {
        // given
        userProfileRepository.save(UserProfileFixture.profile(ownerId, "일등"));
        userProfileRepository.save(UserProfileFixture.profile(otherId, "이등"));
        saveWorkoutJustNow(ownerId);
        saveWorkoutJustNow(ownerId);
        saveWorkoutJustNow(otherId);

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
    @DisplayName("팔로잉 범위면 나와 내가 팔로우한 사람만 센다")
    void getRankingInFollowingScope() throws Exception {
        // given
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(ownerId, "본인"));
        userProfileRepository.save(UserProfileFixture.profile(otherId, "친구"));
        userProfileRepository.save(UserProfileFixture.profile(stranger, "모르는사람"));
        saveFollow(ownerId, otherId);
        saveWorkoutJustNow(stranger);
        saveWorkoutJustNow(stranger);
        saveWorkoutJustNow(otherId);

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
    @DisplayName("내 순위를 조회하면 200과 내 순위를 응답한다")
    void getMyRank() throws Exception {
        // given
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(ownerId);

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
    @DisplayName("기간 안 기록이 없으면 200과 rank null 을 응답한다")
    void getMyRankWhenNoWorkout() throws Exception {
        // given
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        saveWorkoutJustNow(otherId);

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
