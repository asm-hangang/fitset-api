package com.fitset.core.ranking.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.user.domain.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.data.domain.Slice;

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
            Slice<UserDuration> durations,
            List<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new WorkoutDurationRankingResponse(
                IntStream.range(0, durations.getContent().size())
                        .filter(index -> profileByUserId.containsKey(durations.getContent().get(index).userId()))
                        .mapToObj(index -> toUser(
                                firstRank + index,
                                requireNonNull(profileByUserId.get(durations.getContent().get(index).userId())),
                                durations.getContent().get(index).duration()))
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
