package com.fitset.core.ranking.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.user.domain.UserProfile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.data.domain.Slice;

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
            Slice<UserVolume> volumes,
            List<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new WorkoutVolumeRankingResponse(
                IntStream.range(0, volumes.getContent().size())
                        .filter(index -> profileByUserId.containsKey(volumes.getContent().get(index).userId()))
                        .mapToObj(index -> toUser(
                                firstRank + index,
                                requireNonNull(profileByUserId.get(volumes.getContent().get(index).userId())),
                                volumes.getContent().get(index).volume()))
                        .toList(),
                volumes.hasNext());
    }

    private static UserResponse toUser(int rank, UserProfile profile, BigDecimal volume) {
        return new UserResponse(
                rank,
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
    }
}
