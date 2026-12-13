package com.fitset.admin.metrics.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.UserMetricsSnapshot;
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
        List<TopUserResponse> topUsers) {

    public record FunnelResponse(long signupCount, long profileCount, long workoutUserCount) {}

    public record DailyResponse(LocalDate date, long signupCount, long activeUserCount) {}

    public record ProviderResponse(AuthProvider provider, long userCount) {}

    public record GenderResponse(Gender gender, long userCount) {}

    public record LevelResponse(Level level, long userCount) {}

    public record GoalResponse(WorkoutGoal workoutGoal, long userCount) {}

    public record AgeGroupResponse(int ageGroup, long userCount) {}

    public record TopUserResponse(
            UUID userId,
            @Nullable String nickname,
            @Nullable String profileImageUrl,
            long workoutCount,
            long totalDuration,
            BigDecimal totalVolume) {}

    public static UserMetricsResponse of(UserMetricsSnapshot stats, List<UserProfile> topUserProfiles) {
        Map<LocalDate, DailyWorkout> workoutByDate =
                stats.dailyWorkouts().stream().collect(toMap(DailyWorkout::date, identity()));
        Map<AuthProvider, Long> userCountByProvider =
                stats.providers().stream().collect(toMap(ProviderCount::provider, ProviderCount::userCount));
        Map<UUID, UserProfile> profileByUserId =
                topUserProfiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new UserMetricsResponse(
                stats.period().startDate(),
                stats.period().endDate(),
                stats.providers().stream().mapToLong(ProviderCount::userCount).sum(),
                stats.profileSegments().userCount(),
                stats.dailySignups().sumIn(stats.period()),
                stats.dailySignups().sumIn(stats.period().previous()),
                stats.activeUserCount(),
                stats.previousActiveUserCount(),
                stats.dailyActiveUserCount(),
                stats.weeklyActiveUserCount(),
                stats.monthlyActiveUserCount(),
                new FunnelResponse(
                        stats.funnel().signupCount(),
                        stats.funnel().profileCount(),
                        stats.funnel().workoutUserCount()),
                stats.period().dates().stream()
                        .map(date -> new DailyResponse(
                                date,
                                stats.dailySignups().countOn(date),
                                Optional.ofNullable(workoutByDate.get(date))
                                        .map(DailyWorkout::userCount)
                                        .orElse(0L)))
                        .toList(),
                Arrays.stream(AuthProvider.values())
                        .map(provider -> new ProviderResponse(provider, userCountByProvider.getOrDefault(provider, 0L)))
                        .toList(),
                stats.profileSegments().countBy(Gender.class, ProfileSegment::gender).entrySet().stream()
                        .map(entry -> new GenderResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                stats.profileSegments().countBy(Level.class, ProfileSegment::level).entrySet().stream()
                        .map(entry -> new LevelResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                stats.profileSegments().countBy(WorkoutGoal.class, ProfileSegment::workoutGoal).entrySet().stream()
                        .map(entry -> new GoalResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                stats.profileSegments().countByAgeGroup(stats.period().endDate()).entrySet().stream()
                        .map(entry -> new AgeGroupResponse(entry.getKey(), entry.getValue()))
                        .toList(),
                stats.topUsers().stream()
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
