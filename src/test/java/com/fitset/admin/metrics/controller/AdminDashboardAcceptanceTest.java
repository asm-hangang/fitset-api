package com.fitset.admin.metrics.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutPeriod;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.user.UserFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 대시보드 관련 기능")
class AdminDashboardAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("대시보드를 조회하면 200과 누적 수치 및 30일 추이를 응답한다")
    void getDashboard() throws Exception {
        // given
        UUID adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
        UUID author = userRepository.save(UserFixture.userEntity()).getId();
        UUID reporter = userRepository.save(UserFixture.userEntity()).getId();
        Exercise bench = saveBenchPress();
        saveBenchFeed(author, bench);
        Instant now = Instant.now();
        Workout today = new Workout(
                reporter,
                UUID.randomUUID(),
                null,
                new WorkoutPeriod(now, now, 0, now),
                List.of(new WorkoutExercise.Spec(
                        bench.getId(),
                        bench.getExerciseType(),
                        List.of(new WorkoutExercise.SetSpec(BigDecimal.TEN, 5, null, 0)))));
        workoutRepository.save(today);
        reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, author, author));

        // when & then
        mockMvc.perform(get("/api/v1/admin/dashboard").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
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
