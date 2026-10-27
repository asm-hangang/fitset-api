package com.fitset.api.ranking.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.user.UserProfile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record WorkoutVolumeRankOutput(
        int rank,
        UUID userId,
        String nickname,
        String profileImageUrl,
        BigDecimal volume
) {

    private static final int VOLUME_SCALE = 2;

    public static List<WorkoutVolumeRankOutput> ofAll(
            List<UserVolume> volumes,
            Collection<UserProfile> profiles,
            int firstRank
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return IntStream.range(0, volumes.size())
                .mapToObj(index -> of(volumes.get(index), profileByUserId.get(volumes.get(index).userId()), firstRank + index))
                .toList();
    }

    private static WorkoutVolumeRankOutput of(UserVolume volume, UserProfile profile, int rank) {
        return new WorkoutVolumeRankOutput(rank, profile.getUserId(), profile.getNickname(),
                profile.getProfileImageUrl(), volume.volume().setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
    }
}
