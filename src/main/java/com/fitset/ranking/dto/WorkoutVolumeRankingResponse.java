package com.fitset.ranking.dto;

import com.fitset.ranking.domain.VolumeRank;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record WorkoutVolumeRankingResponse(
        int rank,
        UUID userId,
        String nickname,
        String profileImageUrl,
        BigDecimal volume
) {

    private static final int VOLUME_SCALE = 2;

    public static WorkoutVolumeRankingResponse of(VolumeRank volumeRank) {
        UserProfile profile = volumeRank.profile();

        return new WorkoutVolumeRankingResponse(
                volumeRank.rank(),
                profile.userId(),
                profile.nickname(),
                profile.profileImageUrl(),
                volumeRank.volume().setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
    }
}
