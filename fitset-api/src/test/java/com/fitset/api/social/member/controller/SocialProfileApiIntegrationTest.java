package com.fitset.api.social.member.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.workout.WorkoutPersister;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FollowPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class SocialProfileApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_다른_사용자의_프로필을_조회할_수_있다 {

        @Test
        void 운동_수_팔로워_수_팔로잉_수와_내_팔로우_여부를_함께_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, target, "이주한");
            UserPersister.persistProfile(em, other);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, target, bench);
            WorkoutPersister.persistBenchWorkout(em, target, bench);
            FollowPersister.persistFollow(em, me, target);
            FollowPersister.persistFollow(em, other, target);
            FollowPersister.persistFollow(em, target, other);

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value(target.toString()))
                    .andExpect(jsonPath("$.nickname").value("이주한"))
                    .andExpect(jsonPath("$.profileImageUrl").exists())
                    .andExpect(jsonPath("$.workoutCount").value(2))
                    .andExpect(jsonPath("$.weeklyStreak").exists())
                    .andExpect(jsonPath("$.followerCount").value(2))
                    .andExpect(jsonPath("$.followingCount").value(1))
                    .andExpect(jsonPath("$.followedByMe").value(true));
        }

        @Test
        void 지운_운동_기록은_운동_수와_주간_스트릭에_잡히지_않는다() throws Exception {
            // given
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, target);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Instant thisWeek = Instant.now().minus(2, ChronoUnit.HOURS);
            UUID workoutId = WorkoutPersister.persistBenchWorkoutAt(
                    em, target, null, bench, thisWeek, thisWeek.plus(1, ChronoUnit.HOURS));
            WorkoutPersister.deleteWorkout(em, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.workoutCount").value(0))
                    .andExpect(jsonPath("$.weeklyStreak").value(0));
        }

        @Test
        void 팔로우하지_않았으면_followedByMe_가_false() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, target);

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.workoutCount").value(0))
                    .andExpect(jsonPath("$.weeklyStreak").value(0))
                    .andExpect(jsonPath("$.followerCount").value(0))
                    .andExpect(jsonPath("$.followingCount").value(0))
                    .andExpect(jsonPath("$.followedByMe").value(false));
        }

        @Test
        void 이번_주와_지난주에_운동했으면_주간_스트릭이_2() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            UserPersister.persistProfile(em, target);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Instant thisWeek = Instant.now().minus(2, ChronoUnit.HOURS);
            Instant lastWeek = thisWeek.minus(7, ChronoUnit.DAYS);
            WorkoutPersister.persistBenchWorkoutAt(
                    em, target, null, bench, thisWeek, thisWeek.plus(1, ChronoUnit.HOURS));
            WorkoutPersister.persistBenchWorkoutAt(
                    em, target, null, bench, lastWeek, lastWeek.plus(1, ChronoUnit.HOURS));

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.weeklyStreak").value(2));
        }

        @Test
        void 사용자가_없으면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/{userId}/profile", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 내_프로필_경로는_그대로_내_프로필을_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me, "김진호");

            // when & then
            mockMvc.perform(get("/api/v1/users/me/profile")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nickname").value("김진호"))
                    .andExpect(jsonPath("$.gender").exists());
        }
    }
}
