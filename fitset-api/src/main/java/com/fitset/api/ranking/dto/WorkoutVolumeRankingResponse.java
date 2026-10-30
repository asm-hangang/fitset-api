package com.fitset.api.ranking.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.user.profile.UserProfile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutVolumeRankingResponse(
        List<UserResponse> items,
        boolean hasNext
) {

    private static final int VOLUME_SCALE = 2;

    public record UserResponse(
            int rank,
            UUID userId,
            String nickname,
            String profileImageUrl,
            BigDecimal volume
    ) {
    }

    public static WorkoutVolumeRankingResponse of(
            PaginationResponse<UserVolume> volumes,
            List<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new WorkoutVolumeRankingResponse(
                IntStream.range(0, volumes.items().size())
                        .mapToObj(index -> toUser(
                                firstRank + index,
                                requireNonNull(profileByUserId.get(volumes.items().get(index).userId())),
                                volumes.items().get(index).volume()))
                        .toList(),
                volumes.hasNext());
    }

    private static UserResponse toUser(int rank, UserProfile profile, BigDecimal volume) {
        return new UserResponse(
                rank,
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
    }
}
