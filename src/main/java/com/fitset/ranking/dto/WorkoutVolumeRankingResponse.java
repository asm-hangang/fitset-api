package com.fitset.ranking.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.ranking.domain.UserVolume;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutVolumeRankingResponse(
        int rank,
        UUID userId,
        String nickname,
        String profileImageUrl,
        BigDecimal volume
) {

    private static final int VOLUME_SCALE = 2;

    public static List<WorkoutVolumeRankingResponse> ofAll(
            List<UserVolume> volumes,
            Collection<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profilesByUserId =
                profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return IntStream.range(0, volumes.size())
                .mapToObj(index -> of(volumes.get(index), profilesByUserId, firstRank + index))
                .toList();
    }

    private static WorkoutVolumeRankingResponse of(
            UserVolume volume,
            Map<UUID, UserProfile> profilesByUserId,
            int rank
    ) {
        UserProfile profile = profilesByUserId.get(volume.userId());

        return new WorkoutVolumeRankingResponse(rank, profile.getUserId(), profile.getNickname(),
                profile.getProfileImageUrl(), volume.volume().setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
    }
}
