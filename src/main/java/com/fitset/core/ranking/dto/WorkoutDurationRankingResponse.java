package com.fitset.core.ranking.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.global.common.PaginationResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutDurationRankingResponse(
        List<UserResponse> items,
        boolean hasNext
) {

    public record UserResponse(
            int rank,
            UUID userId,
            String nickname,
            String profileImageUrl,
            int duration
    ) {
    }

    public static WorkoutDurationRankingResponse of(
            PaginationResponse<UserDuration> durations,
            List<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new WorkoutDurationRankingResponse(
                IntStream.range(0, durations.items().size())
                        .filter(index -> profileByUserId.containsKey(durations.items().get(index).userId()))
                        .mapToObj(index -> toUser(
                                firstRank + index,
                                requireNonNull(profileByUserId.get(durations.items().get(index).userId())),
                                durations.items().get(index).duration()))
                        .toList(),
                durations.hasNext());
    }

    private static UserResponse toUser(int rank, UserProfile profile, int duration) {
        return new UserResponse(
                rank,
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                duration);
    }
}
