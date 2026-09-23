package com.fitset.ranking.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.ranking.domain.UserDuration;
import com.fitset.user.domain.UserProfile;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutDurationRankingResponse(
        int rank,
        UUID userId,
        String nickname,
        String profileImageUrl,
        int duration
) {

    public static List<WorkoutDurationRankingResponse> ofAll(
            List<UserDuration> durations,
            Collection<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profilesByUserId =
                profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return IntStream.range(0, durations.size())
                .mapToObj(index -> {
                    UserDuration duration = durations.get(index);
                    UserProfile profile = profilesByUserId.get(duration.userId());
                    return new WorkoutDurationRankingResponse(
                            firstRank + index,
                            profile.getUserId(),
                            profile.getNickname(),
                            profile.getProfileImageUrl(),
                            duration.duration());
                })
                .toList();
    }
}
