package com.fitset.admin.metrics.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 지표 관련 기능")
class AdminMetricsAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;
    private UUID member;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
        member = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(member));
        bench = saveBenchPress();
    }

    @Test
    @DisplayName("운동 지표를 조회하면 200과 기간 합계·인기 종목·시간 분포를 응답한다")
    void getWorkoutMetrics() throws Exception {
        // given
        Instant startedAt = Instant.now().minus(3, ChronoUnit.HOURS);
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(member, null, bench.getId(), startedAt, startedAt.plus(2, ChronoUnit.HOURS)));

        // when & then
        mockMvc.perform(get("/api/v1/admin/metrics/workouts")
                        .param("days", "7")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily.length()").value(7))
                .andExpect(jsonPath("$.current.workoutCount").value(1))
                .andExpect(jsonPath("$.current.setCount").value(2))
                .andExpect(jsonPath("$.current.totalDuration").value(3600))
                .andExpect(jsonPath("$.previous.workoutCount").value(0))
                .andExpect(jsonPath("$.topExercises[0].name").value(ExerciseFixture.BENCH_PRESS_NAME))
                .andExpect(jsonPath("$.muscles[0].setCount").value(2))
                .andExpect(jsonPath("$.durations[3].workoutCount").value(1))
                .andExpect(jsonPath("$.timeSlots[0].workoutCount").value(1));
    }

    @Test
    @DisplayName("사용자 지표를 조회하면 200과 가입 흐름·분포·활성 사용자를 응답한다")
    void getUserMetrics() throws Exception {
        // given
        Instant startedAt = Instant.now().minus(3, ChronoUnit.HOURS);
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(member, null, bench.getId(), startedAt, startedAt.plus(2, ChronoUnit.HOURS)));

        // when & then
        mockMvc.perform(get("/api/v1/admin/metrics/users")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily.length()").value(30))
                .andExpect(jsonPath("$.totalUserCount").value(1))
                .andExpect(jsonPath("$.funnel.signupCount").value(1))
                .andExpect(jsonPath("$.funnel.profileCount").value(1))
                .andExpect(jsonPath("$.funnel.workoutUserCount").value(1))
                .andExpect(jsonPath("$.monthlyActiveUserCount").value(1))
                .andExpect(jsonPath("$.genders[0].gender").value("MALE"))
                .andExpect(jsonPath("$.genders[0].userCount").value(1))
                .andExpect(jsonPath("$.topUsers[0].nickname").value(UserProfileFixture.nicknameOf(member)));
    }

    @Test
    @DisplayName("소셜 지표를 조회하면 200과 활동 합계와 좋아요가 많은 피드를 응답한다")
    void getSocialMetrics() throws Exception {
        // given
        UUID feedId = saveBenchFeed(member, bench);
        UUID fan = userRepository.save(UserFixture.userEntity("fan@fitset.app")).getId();
        feedLikeRepository.save(new FeedLike(feedId, fan));

        // when & then
        mockMvc.perform(get("/api/v1/admin/metrics/social")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.current.feedCount").value(1))
                .andExpect(jsonPath("$.current.likeCount").value(1))
                .andExpect(jsonPath("$.topFeeds[0].id").value(feedId.toString()))
                .andExpect(jsonPath("$.topFeeds[0].likeCount").value(1));
    }

    @Test
    @DisplayName("기간이 180일을 넘으면 400 INVALID_REQUEST 를 응답한다")
    void badRequestWhenPeriodTooLong() throws Exception {
        mockMvc.perform(get("/api/v1/admin/metrics/workouts")
                        .param("days", "181")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
