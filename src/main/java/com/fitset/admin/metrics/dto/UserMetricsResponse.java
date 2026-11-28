package com.fitset.admin.metrics.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.metrics.domain.DailyCounts;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProfileSegments;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.SignupFunnel;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UserMetricsResponse(
        LocalDate startDate,
        LocalDate endDate,
        long totalUserCount,
        long profileUserCount,
        long signupCount,
        long previousSignupCount,
        long activeUserCount,
        long previousActiveUserCount,
        long dailyActiveUserCount,
        long weeklyActiveUserCount,
        long monthlyActiveUserCount,
        FunnelResponse funnel,
        List<DailyResponse> daily,
        List<ProviderResponse> providers,
        List<GenderResponse> genders,
        List<LevelResponse> levels,
        List<GoalResponse> goals,
        List<AgeGroupResponse> ageGroups,
        List<TopUserResponse> topUsers
) {

    public record FunnelResponse(
            long signupCount,
            long profileCount,
            long workoutUserCount
    ) {
    }

    public record DailyResponse(
            LocalDate date,
            long signupCount,
            long activeUserCount
    ) {
    }

    public record ProviderResponse(
            AuthProvider provider,
            long userCount
    ) {
    }

    public record GenderResponse(
            Gender gender,
            long userCount
    ) {
    }

    public record LevelResponse(
            Level level,
            long userCount
    ) {
    }

    public record GoalResponse(
            WorkoutGoal workoutGoal,
            long userCount
    ) {
    }

    public record AgeGroupResponse(
            int ageGroup,
            long userCount
    ) {
    }

    public record TopUserResponse(
            UUID userId,
            @Nullable String nickname,
            @Nullable String profileImageUrl,
            long workoutCount,
            long totalDuration,
            BigDecimal totalVolume
    ) {
    }

    public static UserMetricsResponse of(
            MetricsPeriod period,
            DailyCounts dailySignups,
            List<DailyWorkout> dailyWorkouts,
            long activeUserCount,
            long previousActiveUserCount,
            long dailyActiveUserCount,
            long weeklyActiveUserCount,
            long monthlyActiveUserCount,
            SignupFunnel funnel,
            List<ProviderCount> providers,
            ProfileSegments profileSegments,
            List<UserWorkoutStat> topUsers,
            List<UserProfile> topUserProfiles
    ) {
        Map<LocalDate, DailyWorkout> workoutByDate = dailyWorkouts.stream().collect(toMap(DailyWorkout::date, identity()));
        Map<AuthProvider, Long> userCountByProvider = providers.stream()
                .collect(toMap(ProviderCount::provider, ProviderCount::userCount));
        Map<UUID, UserProfile> profileByUserId = topUserProfiles.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new UserMetricsResponse(
                period.startDate(),
                period.endDate(),
                providers.stream().mapToLong(ProviderCount::userCount).sum(),
                profileSegments.userCount(),
                dailySignups.sumIn(period),
                dailySignups.sumIn(period.previous()),
                activeUserCount,
                previousActiveUserCount,
                dailyActiveUserCount,
                weeklyActiveUserCount,
                monthlyActiveUserCount,
                new FunnelResponse(funnel.signupCount(), funnel.profileCount(), funnel.workoutUserCount()),
                period.dates().stream()
                        .map(date -> new DailyResponse(
                                date,
                                dailySignups.countOn(date),
                                Optional.ofNullable(workoutByDate.get(date)).map(DailyWorkout::userCount).orElse(0L)))
                        .toList(),
                Arrays.stream(AuthProvider.values())
                        .map(provider -> new ProviderResponse(provider, userCountByProvider.getOrDefault(provider, 0L)))
                        .toList(),
                profileSegments.countBy(Gender.class, ProfileSegment::gender).entrySet().stream()
                        .map(entry -> new GenderResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                profileSegments.countBy(Level.class, ProfileSegment::level).entrySet().stream()
                        .map(entry -> new LevelResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                profileSegments.countBy(WorkoutGoal.class, ProfileSegment::workoutGoal).entrySet().stream()
                        .map(entry -> new GoalResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                profileSegments.countByAgeGroup(period.endDate()).entrySet().stream()
                        .map(entry -> new AgeGroupResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                topUsers.stream()
                        .map(stat -> toTopUser(stat, profileByUserId.get(stat.userId())))
                        .toList());
    }

    private static TopUserResponse toTopUser(UserWorkoutStat stat, @Nullable UserProfile profile) {
        return new TopUserResponse(
                stat.userId(),
                profile == null ? null : profile.getNickname().getValue(),
                profile == null ? null : profile.getProfileImageUrl().getValue(),
                stat.workoutCount(),
                stat.totalDuration(),
                stat.totalVolume());
    }
}
