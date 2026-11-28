package com.fitset.core.ranking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.auth.service.AccountService;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingPeriod;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.repository.RankingBoardRedisRepository;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("랭킹 보드 (실제 커밋)")
class RankingBoardIntegrationTest extends AcceptanceTestSupport {

    private static final List<String> RANKING_PATHS = List.of(
            "/api/v1/rankings/workout-volume", "/api/v1/rankings/workout-volume/me",
            "/api/v1/rankings/workout-duration", "/api/v1/rankings/workout-duration/me");

    @Autowired
    RankingBoardRedisRepository rankingBoardRedisRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    AccountService accountService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    JsonMapper jsonMapper;

    private final UUID me = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private EquipmentCategory barbell;
    private MuscleCategory chest;
    private MuscleCategory triceps;
    private Exercise bench;

    @BeforeEach
    void seed() {
        clearBoards();
        userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
        userProfileRepository.save(UserProfileFixture.profile(followee, "친구"));
        userProfileRepository.save(UserProfileFixture.profile(stranger, "남남"));
        followRepository.save(new Follow(me, followee));
        barbell = equipmentCategoryRepository.save(EquipmentCategoryFixture.barbellEntity());
        chest = muscleCategoryRepository.save(MuscleCategoryFixture.chestEntity());
        triceps = muscleCategoryRepository.save(MuscleCategoryFixture.tricepsEntity());
        bench = exerciseRepository.save(ExerciseFixture.benchPressEntity(barbell.getId()));
        exerciseMuscleRepository.saveAll(
                ExerciseFixture.benchPressMuscles(bench.getId(), chest.getId(), triceps.getId()));
    }

    @AfterEach
    void cleanUp() {
        List.of(me, followee, stranger).forEach(accountService::withdraw);
        transactionTemplate.executeWithoutResult(status -> {
            exerciseMuscleRepository.deleteAll(exerciseMuscleRepository.findAll().stream()
                    .filter(mapping -> mapping.getExerciseId().equals(bench.getId()))
                    .toList());
            exerciseRepository.delete(bench);
            muscleCategoryRepository.deleteAll(List.of(chest, triceps));
            equipmentCategoryRepository.delete(barbell);
        });
        clearBoards();
    }

    @Test
    @DisplayName("보드를 다시 만들면 204 이고 볼륨·운동 시간 랭킹과 내 순위가 DB 집계와 같게 나온다")
    void rebuiltBoardsMatchQueryResults() throws Exception {
        // given
        saveWorkoutJustNow(me);
        saveWorkoutJustNow(followee);
        saveWorkoutJustNow(followee);
        saveWorkoutJustNow(stranger);
        List<String> fromQuery = rankingResponsesOf(me);

        // when
        mockMvc.perform(put("/internal/v1/ranking-boards")).andExpect(status().isNoContent());

        // then
        assertThat(redisTemplate.hasKey(RankingBoard.WORKOUT_VOLUME.keyOf(currentWeek())))
                .isTrue();
        assertThat(rankingResponsesOf(me)).isEqualTo(fromQuery);
    }

    @Test
    @DisplayName("보드가 있으면 기록을 저장하거나 지운 사용자의 합계가 커밋 뒤 비동기로 보드에 반영된다")
    void appliesWorkoutChangesAfterCommit() throws Exception {
        // given
        saveWorkoutJustNow(followee);
        mockMvc.perform(put("/internal/v1/ranking-boards")).andExpect(status().isNoContent());

        // when
        UUID workoutId = createWorkoutJustNow(me);

        // then
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(standingOf(RankingBoard.WORKOUT_DURATION, me).score()).isEqualTo(3600L);
            assertThat(standingOf(RankingBoard.WORKOUT_VOLUME, me).participantCount())
                    .isEqualTo(2);
        });

        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(standingOf(RankingBoard.WORKOUT_DURATION, me))
                        .isEqualTo(RankingStanding.unranked(1)));
    }

    private RankingStanding standingOf(RankingBoard board, UUID userId) {
        return rankingBoardRedisRepository
                .findStanding(board, currentWeek(), RankingAudience.everyone(), userId)
                .orElseThrow();
    }

    private void saveWorkoutJustNow(UUID userId) {
        Instant now = Instant.now();
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), now.minusSeconds(3600), now));
    }

    private UUID createWorkoutJustNow(UUID userId) throws Exception {
        Instant now = Instant.now();
        String body =
                """
                {
                  "clientId": "%s",
                  "startedAt": "%s",
                  "endedAt": "%s",
                  "activeDuration": 3600,
                  "exercises": [
                    { "exerciseId": "%s", "sets": [ { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 } ] }
                  ],
                  "feed": { "content": "오운완", "visibility": "PUBLIC", "hideWeight": false }
                }"""
                        .formatted(UUID.randomUUID(), now.minusSeconds(3600), now, bench.getId());
        String response = mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(jsonMapper.readTree(response).get("id").asString());
    }

    private List<String> rankingResponsesOf(UUID userId) throws Exception {
        List<String> responses = new ArrayList<>();
        for (String path : RANKING_PATHS) {
            for (String scope : List.of("ALL", "FOLLOWING")) {
                responses.add(mockMvc.perform(get(path)
                                .param("period", "WEEKLY")
                                .param("scope", scope)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());
            }
        }
        return responses;
    }

    private void clearBoards() {
        RankingWindow.allOf(Instant.now()).forEach(window -> {
            for (RankingBoard board : RankingBoard.values()) {
                redisTemplate.delete(board.keyOf(window));
            }
        });
    }

    private static RankingWindow currentWeek() {
        return RankingWindow.of(RankingPeriod.WEEKLY, Instant.now());
    }
}
