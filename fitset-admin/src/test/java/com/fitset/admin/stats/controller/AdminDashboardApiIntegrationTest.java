package com.fitset.admin.stats.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.domain.fixture.report.ReportFixture;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.report.ReportTargetType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AdminDashboardApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 관리자는_서비스_지표를_조회할_수_있다 {

        @Test
        void 조회하면_200과_누적_수치_및_30일_추이() throws Exception {
            // given
            UUID adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
            UUID author = userRepository.save(UserFixture.userEntity()).getId();
            UUID reporter = userRepository.save(UserFixture.userEntity()).getId();
            Exercise bench = saveBenchPress();
            saveBenchFeed(author, bench);
            Instant now = Instant.now();
            workoutRepository.save(WorkoutFixture.benchWorkout(reporter, bench.getId(), now, now.plus(2, ChronoUnit.HOURS)));
            reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, author, author));

            // when & then
            mockMvc.perform(get("/api/v1/admin/dashboard")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalUserCount").value(2))
                    .andExpect(jsonPath("$.todaySignupCount").value(2))
                    .andExpect(jsonPath("$.weekSignupCount").value(2))
                    .andExpect(jsonPath("$.totalWorkoutCount").value(2))
                    .andExpect(jsonPath("$.totalFeedCount").value(1))
                    .andExpect(jsonPath("$.receivedReportCount").value(1))
                    .andExpect(jsonPath("$.daily.length()").value(30))
                    .andExpect(jsonPath("$.daily[29].signupCount").value(2))
                    .andExpect(jsonPath("$.daily[29].workoutCount").value(1))
                    .andExpect(jsonPath("$.daily[29].workoutUserCount").value(1));
        }
    }
}
