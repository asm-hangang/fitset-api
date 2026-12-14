package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.auth.service.AuthenticationService;
import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.social.cache.RedisFeedTimelineCache;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("홈 피드 타임라인·카드 캐시 (실제 커밋)")
@Tag("integration")
class FeedTimelineIntegrationTest extends AcceptanceTestSupport {

    @Autowired
    RedisFeedTimelineCache redisFeedTimelineCache;

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    FeedFanOutOutboxRepository feedFanOutOutboxRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private final UUID author = UUID.randomUUID();
    private final UUID follower = UUID.randomUUID();
    private EquipmentCategory barbell;
    private MuscleCategory chest;
    private MuscleCategory triceps;
    private Exercise bench;

    @BeforeEach
    void seed() {
        userProfileRepository.save(UserProfileFixture.profile(author, "작성자"));
        userProfileRepository.save(UserProfileFixture.profile(follower, "팔로워"));
        barbell = equipmentCategoryRepository.save(EquipmentCategoryFixture.barbellEntity());
        chest = muscleCategoryRepository.save(MuscleCategoryFixture.chestEntity());
        triceps = muscleCategoryRepository.save(MuscleCategoryFixture.tricepsEntity());
        bench = exerciseRepository.save(
                ExerciseFixture.benchPressWithMuscles(barbell.getId(), chest.getId(), triceps.getId()));
    }

    @AfterEach
    void cleanUp() {
        transactionTemplate.executeWithoutResult(status -> feedFanOutOutboxRepository.deleteAllInBatch());
        authenticationService.withdraw(author);
        authenticationService.withdraw(follower);
        transactionTemplate.executeWithoutResult(status -> {
            exerciseRepository.delete(bench);
            muscleCategoryRepository.deleteAll(List.of(chest, triceps));
            equipmentCategoryRepository.delete(barbell);
        });
        redisFeedTimelineCache.deleteByUserId(author);
        redisFeedTimelineCache.deleteByUserId(follower);
    }

    @Test
    @DisplayName("팔로워 타임라인이 있으면 새 공개 피드는 커밋 뒤 비동기로 맨 앞에 들어가고, 언팔로우하면 타임라인이 지워진다")
    void fansOutNewFeedAndResetsOnUnfollow() throws Exception {
        // given
        UUID firstFeedId = createWorkoutFeed();
        mockMvc.perform(post("/api/v1/users/{userId}/followers", author)
                        .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(firstFeedId.toString()));

        // when
        UUID secondFeedId = createWorkoutFeed();

        // then
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(redisFeedTimelineCache.findFeedIds(follower, 0, 10)).containsExactly(secondFeedId, firstFeedId);
            assertThat(feedFanOutOutboxRepository.findAll())
                    .extracting(FeedFanOutOutbox::getFeedId)
                    .doesNotContain(secondFeedId);
        });
        assertThat(redisFeedTimelineCache.isReady(follower)).isTrue();

        mockMvc.perform(delete("/api/v1/users/{userId}/followers", author)
                        .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(status().isNoContent());
        assertThat(redisFeedTimelineCache.isReady(follower)).isFalse();
    }

    @Test
    @DisplayName("팔로워가 본 카드는 캐시되지만, 기록을 고치면 바로 새 요약이 보이고 지우면 홈 피드에서 사라진다")
    void cardCacheFollowsUpdateAndDelete() throws Exception {
        // given
        UUID feedId = createWorkoutFeed();
        UUID workoutId = feedRepository.findById(feedId).orElseThrow().getWorkoutId();
        mockMvc.perform(post("/api/v1/users/{userId}/followers", author)
                        .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items[0].setCount").value(1));

        // when
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "routineId": null,
                                  "startedAt": "2026-07-03T09:00:00Z",
                                  "endedAt": "2026-07-03T10:05:00Z",
                                  "activeDuration": 3600,
                                  "exercises": [
                                    { "exerciseId": "%s", "sets": [
                                      { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 },
                                      { "weight": 70.0, "reps": 8, "duration": 40, "rest": 90 } ] }
                                  ]
                                }"""
                                        .formatted(bench.getId())))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items[0].id").value(feedId.toString()))
                .andExpect(jsonPath("$.items[0].setCount").value(2));

        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    @DisplayName("커밋 뒤 fan-out 이 안 된 채 남은 아웃박스는 CronJob 의 재전송이 팔로워 타임라인에 넣고 지운다")
    void relaysLeftOutbox() throws Exception {
        // given
        UUID firstFeedId = createWorkoutFeed();
        mockMvc.perform(post("/api/v1/users/{userId}/followers", author)
                        .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items[0].id").value(firstFeedId.toString()));
        UUID lostFeedId = transactionTemplate.execute(status -> saveBenchFeed(author, bench));
        transactionTemplate.executeWithoutResult(
                status -> feedFanOutOutboxRepository.save(new FeedFanOutOutbox(lostFeedId)));
        jdbcTemplate.update("update feed_fan_out_outbox set created_at = created_at - interval 1 minute");

        // when
        mockMvc.perform(post("/internal/v1/feed-fan-out-relays")).andExpect(status().isNoContent());

        // then
        assertThat(redisFeedTimelineCache.findFeedIds(follower, 0, 10)).containsExactly(lostFeedId, firstFeedId);
        assertThat(feedFanOutOutboxRepository.findAll())
                .extracting(FeedFanOutOutbox::getFeedId)
                .doesNotContain(lostFeedId);
    }

    @Test
    @DisplayName("동일한 운동을 동시에 열 번 커밋해도 201과 같은 피드를 반환하며 한 건만 남는다")
    void concurrentlyCommitsOneWorkoutAndFeed() throws Exception {
        UUID clientId = UUID.randomUUID();
        CyclicBarrier start = new CyclicBarrier(10);
        Callable<UUID> commit = () -> {
            start.await(10, TimeUnit.SECONDS);
            return createWorkoutFeed(clientId);
        };
        try (var pool = Executors.newFixedThreadPool(10)) {
            var results = pool.invokeAll(Collections.nCopies(10, commit), 40, TimeUnit.SECONDS);
            UUID feedId = results.getFirst().get();
            for (var result : results) {
                assertThat(result.get()).isEqualTo(feedId);
            }
            assertThat(workoutRepository.countByUserIdAndDeletedAtIsNull(author))
                    .isOne();
            await().atMost(Duration.ofSeconds(10))
                    .untilAsserted(() -> assertThat(redisFeedTimelineCache.findFeedIds(author, 0, 10))
                            .containsExactly(feedId));
        }
    }

    private UUID createWorkoutFeed() throws Exception {
        return createWorkoutFeed(UUID.randomUUID());
    }

    private UUID createWorkoutFeed(UUID clientId) throws Exception {
        String body =
                """
                {
                  "clientId": "%s",
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    { "exerciseId": "%s", "sets": [ { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 } ] }
                  ],
                  "feed": { "content": "오운완", "visibility": "PUBLIC", "hideWeight": false }
                }"""
                        .formatted(clientId, bench.getId());
        String response = mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        UUID workoutId = UUID.fromString(jsonMapper.readTree(response).get("id").asString());

        return feedRepository.findByWorkoutId(workoutId).orElseThrow().getId();
    }
}
