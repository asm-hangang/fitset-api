package com.fitset.api.ranking.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.user.UserProfile;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutDurationRankOutput(
        int rank,
        UUID userId,
        String nickname,
        String profileImageUrl,
        int duration
) {

    public static List<WorkoutDurationRankOutput> ofAll(
            List<UserDuration> durations,
            Collection<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return IntStream.range(0, durations.size())
                .mapToObj(index -> of(durations.get(index), profileByUserId.get(durations.get(index).userId()), firstRank + index))
                .toList();
    }

    private static WorkoutDurationRankOutput of(UserDuration duration, UserProfile profile, int rank) {
        return new WorkoutDurationRankOutput(rank, profile.getUserId(), profile.getNickname(),
                profile.getProfileImageUrl(), duration.duration());
    }
}
