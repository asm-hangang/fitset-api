package com.fitset.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.social.follow.Follow;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("소셜 프로필 관련 기능")
class SocialProfileAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("다른 사용자의 프로필을 조회하면 운동 수·팔로워 수·팔로잉 수와 내 팔로우 여부를 함께 준다")
    void getProfile() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));
        userProfileRepository.save(UserProfileFixture.profile(other));
        Exercise bench = saveBenchPress();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(target, null, bench.getId()));
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(target, null, bench.getId()));
        followRepository.save(new Follow(me, target));
        followRepository.save(new Follow(other, target));
        followRepository.save(new Follow(target, other));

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
    @DisplayName("지운 운동 기록은 운동 수와 주간 스트릭에 잡히지 않는다")
    void profileExcludesDeletedWorkout() throws Exception {
        // given
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));
        Exercise bench = saveBenchPress();
        Instant thisWeek = Instant.now().minus(2, ChronoUnit.HOURS);
        UUID workoutId = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(target, null, bench.getId(), thisWeek, thisWeek.plus(1, ChronoUnit.HOURS))).getId();
        workoutRepository.getByIdAndDeletedAtIsNull(workoutId).delete();

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workoutCount").value(0))
                .andExpect(jsonPath("$.weeklyStreak").value(0));
    }

    @Test
    @DisplayName("팔로우하지 않았으면 followedByMe 가 false 이다")
    void getProfileWhenNotFollowing() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));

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
    @DisplayName("이번 주와 지난주에 운동했으면 주간 스트릭이 2 이다")
    void weeklyStreakOfTwoWeeks() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));
        Exercise bench = saveBenchPress();
        Instant thisWeek = Instant.now().minus(2, ChronoUnit.HOURS);
        Instant lastWeek = thisWeek.minus(7, ChronoUnit.DAYS);
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(target, null, bench.getId(), thisWeek, thisWeek.plus(1, ChronoUnit.HOURS)));
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(target, null, bench.getId(), lastWeek, lastWeek.plus(1, ChronoUnit.HOURS)));

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/profile", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyStreak").value(2));
    }

    @Test
    @DisplayName("내 프로필 경로는 그대로 내 프로필을 준다")
    void getMyProfileByMePath() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));

        // when & then
        mockMvc.perform(get("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("김진호"))
                .andExpect(jsonPath("$.gender").exists());
    }
}
