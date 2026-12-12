package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.auth.service.AuthenticationService;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.store.RedisFeedReactionCountStore;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("좋아요·댓글 수 write-back (실제 커밋)")
@Tag("integration")
class FeedReactionCountIntegrationTest extends AcceptanceTestSupport {

    @Autowired
    AuthenticationService authenticationService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Autowired
    RedisFeedReactionCountStore redisFeedReactionCountStore;

    private final UUID author = UUID.randomUUID();
    private final UUID fan = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;
    private UUID feedId;

    @BeforeEach
    void seed() {
        redisTemplate.delete(List.of(
                "feed-reaction:{dirty}:pending",
                "feed-reaction:{dirty}:flushing",
                "feed-reaction:touched",
                "feed-reaction:reconciling",
                "feed-reaction:lock"));
        userProfileRepository.save(UserProfileFixture.profile(author, "작성자"));
        userProfileRepository.save(UserProfileFixture.profile(fan, "팬이에요"));
        userProfileRepository.save(UserProfileFixture.profile(other, "다른팬"));
        bench = transactionTemplate.execute(status -> saveBenchPress());
        feedId = transactionTemplate.execute(status -> saveBenchFeed(author, bench));
    }

    @AfterEach
    void cleanUp() {
        authenticationService.withdraw(author);
        authenticationService.withdraw(fan);
        authenticationService.withdraw(other);
        transactionTemplate.executeWithoutResult(status -> {
            exerciseRepository.delete(bench);
            muscleCategoryRepository.deleteAll(muscleCategoryRepository.findAll().stream()
                    .filter(muscle -> List.of("가슴", "삼두").contains(muscle.getName()))
                    .toList());
            equipmentCategoryRepository.deleteById(bench.getEquipmentId());
        });
    }

    @Test
    @DisplayName("좋아요는 피드 행을 고치지 않고 바로 수에 보이며, 반영하면 컬럼에 쌓이고 취소도 같은 길로 줄어든다")
    void likesAreWrittenBackToColumn() throws Exception {
        // when
        like(fan);
        like(other);

        // then
        assertLikeCount(2);
        assertThat(persistedLikeCount()).isZero();

        // when
        mockMvc.perform(post("/internal/v1/feed-reaction-count-flushes")).andExpect(status().isNoContent());

        // then
        assertThat(persistedLikeCount()).isEqualTo(2);
        assertLikeCount(2);

        // when
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isNoContent());

        // then
        assertLikeCount(1);
        mockMvc.perform(post("/internal/v1/feed-reaction-count-flushes")).andExpect(status().isNoContent());
        assertThat(persistedLikeCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("변경 목록까지 잃어도 전체 보정은 커밋된 원본에서 복구한다")
    void reconcilesAllWithoutTracking() throws Exception {
        like(fan);
        redisTemplate.delete(List.of("feed-reaction:touched", "feed-reaction:count:" + feedId));
        mockMvc.perform(put("/internal/v1/feed-reaction-counts").param("all", "true"))
                .andExpect(status().isNoContent());
        assertThat(persistedLikeCount()).isEqualTo(1);
        assertLikeCount(1);
    }

    @Test
    @DisplayName("Redis 의 수를 잃어도 보정하면 원본 좋아요 수로 돌아온다")
    void reconcileRecoversLostCounts() throws Exception {
        // given
        like(fan);
        like(other);
        redisTemplate.delete("feed-reaction:count:" + feedId);
        assertLikeCount(0);

        // when
        mockMvc.perform(put("/internal/v1/feed-reaction-counts")).andExpect(status().isNoContent());

        // then
        assertThat(persistedLikeCount()).isEqualTo(2);
        assertLikeCount(2);
    }

    @Test
    @DisplayName("지난 반영의 Redis 정리가 안 됐어도, 다음 반영이 남은 피드를 지금 수로 다시 덮어써 수가 두 번 더해지지 않는다")
    void flushIsIdempotentAfterCleanupFailure() throws Exception {
        // given
        like(fan);
        try (var batch = redisFeedReactionCountStore.beginFlush().orElseThrow()) {
            batch.items()
                    .forEach(count ->
                            transactionTemplate.executeWithoutResult(status -> feedRepository.updateReactionCounts(
                                    count.feedId(), count.likeCount(), count.commentCount())));
        }
        like(other);

        // when
        mockMvc.perform(post("/internal/v1/feed-reaction-count-flushes")).andExpect(status().isNoContent());

        // then
        assertThat(persistedLikeCount()).isEqualTo(2);
        assertLikeCount(2);
    }

    @Test
    @DisplayName("댓글을 달고 지우면 댓글 수도 같은 길로 늘었다 줄어든다")
    void commentsAreCountedTheSameWay() throws Exception {
        // when
        String response = mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(fan))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"멋져요\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        mockMvc.perform(post("/internal/v1/feed-reaction-count-flushes")).andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(fan)))
                .andExpect(jsonPath("$.items[0].commentCount").value(1));

        // when
        String commentId = JsonPath.read(response, "$.commentId");
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(fan)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(fan)))
                .andExpect(jsonPath("$.items[0].commentCount").value(0));
    }

    private void like(UUID userId) throws Exception {
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());
    }

    private void assertLikeCount(long expected) throws Exception {
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(fan)))
                .andExpect(jsonPath("$.items[0].likeCount").value(expected));
    }

    private long persistedLikeCount() {
        return feedRepository
                .findReactionCountsByIdIn(List.of(feedId))
                .getFirst()
                .likeCount();
    }
}
