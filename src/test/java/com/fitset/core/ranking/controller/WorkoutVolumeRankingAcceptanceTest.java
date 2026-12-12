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
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("볼륨 랭킹 관련 기능")
class WorkoutVolumeRankingAcceptanceTest extends AcceptanceTestSupport {

    private UUID ownerId;
    private UUID otherId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        bench = saveBenchPress();
    }

    // 기간은 서버가 지금 시각에서 끊으므로, 기록도 지금 시각에 남겨야 이번 주에 든다.
    private void saveWorkoutJustNow(UUID userId) {
        Instant now = Instant.now();
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), now.minusSeconds(3600), now));
    }

    private ResultActions requestRanking() throws Exception {
        return mockMvc.perform(get("/api/v1/rankings/workout-volume")
                .param("period", "WEEKLY")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
    }

    private ResultActions requestMyRank() throws Exception {
        return mockMvc.perform(get("/api/v1/rankings/workout-volume/me")
                .param("period", "WEEKLY")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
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
        mockMvc.perform(get("/api/v1/rankings/workout-volume")
                        .param("period", "WEEKLY")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("볼륨 랭킹을 조회하면 200과 순위 목록을 응답한다")
    void getRanking() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId, "일등"));
        userProfileRepository.save(UserProfileFixture.profile(otherId, "이등"));
        saveWorkoutJustNow(ownerId);
        saveWorkoutJustNow(ownerId);
        saveWorkoutJustNow(otherId);

        requestRanking()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].rank").value(1))
                .andExpect(jsonPath("$.items[0].nickname").value("일등"))
                .andExpect(jsonPath("$.items[0].volume").value(2160.00))
                .andExpect(jsonPath("$.items[1].rank").value(2))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("기록이 없으면 200과 빈 목록을 응답한다")
    void getRankingWhenEmpty() throws Exception {
        requestRanking()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("토큰이 없으면 401 을 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/rankings/workout-volume").param("period", "WEEKLY"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("내 순위를 조회하면 200과 내 순위를 응답한다")
    void getMyRank() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(ownerId);

        requestMyRank()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").value(2))
                .andExpect(jsonPath("$.volume").value(1080.00))
                .andExpect(jsonPath("$.participantCount").value(2));
    }

    @Test
    @DisplayName("기간 안 기록이 없으면 200과 rank null 을 응답한다")
    void getMyRankWhenNoWorkout() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        saveWorkoutJustNow(otherId);

        requestMyRank()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").value((Object) null))
                .andExpect(jsonPath("$.volume").value(0.00))
                .andExpect(jsonPath("$.participantCount").value(1));
    }

    @Test
    @DisplayName("팔로잉 범위면 나와 내가 팔로우한 사람만 순위를 매긴다")
    void getRankingInFollowingScope() throws Exception {
        // given
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(ownerId, "본인"));
        userProfileRepository.save(UserProfileFixture.profile(otherId, "친구"));
        userProfileRepository.save(UserProfileFixture.profile(stranger, "모르는사람"));
        saveFollow(ownerId, otherId);
        saveWorkoutJustNow(stranger);
        saveWorkoutJustNow(stranger);
        saveWorkoutJustNow(stranger);
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(otherId);
        saveWorkoutJustNow(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/rankings/workout-volume")
                        .param("period", "WEEKLY")
                        .param("scope", "FOLLOWING")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].nickname").value("친구"))
                .andExpect(jsonPath("$.items[1].nickname").value("본인"));
        mockMvc.perform(get("/api/v1/rankings/workout-volume/me")
                        .param("period", "WEEKLY")
                        .param("scope", "FOLLOWING")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rank").value(2))
                .andExpect(jsonPath("$.participantCount").value(2));
    }
}
