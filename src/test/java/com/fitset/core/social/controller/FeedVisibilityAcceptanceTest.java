package com.fitset.core.social.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("피드 공개 범위")
class FeedVisibilityAcceptanceTest extends FeedAcceptanceSupport {
    @Test
    @DisplayName("팔로우하지 않은 사용자의 피드는 목록에 없다")
    void getFeedsExcludesNotFollowed() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(stranger));
        saveBenchFeed(stranger);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("팔로우한 사용자의 나만 보기는 빠지고 내 나만 보기는 보인다")
    void getFeedsShowsOnlyMyPrivate() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(friend));
        saveFollow(me, friend);
        Exercise bench = saveBenchPress();
        saveBenchFeed(friend, bench, FeedVisibility.PRIVATE, false);
        UUID friendPublic = saveBenchFeed(friend, bench, FeedVisibility.PUBLIC, false);
        UUID myPrivate = saveBenchFeed(me, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(myPrivate.toString()))
                .andExpect(jsonPath("$.items[1].id").value(friendPublic.toString()));
    }

    @Test
    @DisplayName("무게를 숨긴 피드는 작성자가 아니면 중량이 null 이다")
    void hideWeightHidesFromOthers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(friend));
        saveFollow(me, friend);
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(friend, bench, FeedVisibility.PUBLIC, true);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items[0].hideWeight").value(true))
                .andExpect(jsonPath("$.items[0].totalVolume").value(nullValue()))
                .andExpect(jsonPath("$.items[0].maxWeight").value(nullValue()))
                .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                .andExpect(jsonPath("$.items[0].setCount").value(2));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(10));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
    }

    @Test
    @DisplayName("비공개 피드는 작성자가 아니면 상세·댓글·좋아요가 403 FEED_FORBIDDEN 을 응답한다")
    void privateFeedForbiddenForOthers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID author = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(author));
        saveFollow(me, author);
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(COMMENT_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
    }

    @Test
    @DisplayName("사용자 피드의 비공개는 작성자 본인에게만 보인다")
    void getUserFeedsShowsPrivateOnlyToAuthor() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID follower = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author));
        userProfileRepository.save(UserProfileFixture.profile(follower));
        userProfileRepository.save(UserProfileFixture.profile(stranger));
        saveFollow(follower, author);
        Exercise bench = saveBenchPress();
        saveBenchFeed(author, bench, FeedVisibility.PUBLIC, false);
        saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(jsonPath("$.items.length()").value(2));
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
    }

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";
}
