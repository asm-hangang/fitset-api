package com.fitset.admin.stats.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.auth.AdminAccountPersister;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.report.ReportPersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import com.fitset.core.domain.fixture.workout.WorkoutPersister;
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
            UUID adminId = AdminAccountPersister.persistAdmin(em);
            UUID author = UserPersister.persistUser(em);
            UUID reporter = UserPersister.persistUser(em);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            FeedPersister.persistBenchFeed(em, author, bench);
            Instant now = Instant.now();
            WorkoutPersister.persistBenchWorkoutAt(em, reporter, bench, now, now.plus(2, ChronoUnit.HOURS));
            ReportPersister.persistReport(em, reporter, ReportTargetType.USER, author, author);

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
