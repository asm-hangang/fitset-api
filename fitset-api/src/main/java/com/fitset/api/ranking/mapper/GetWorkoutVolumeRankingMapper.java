package com.fitset.api.ranking.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.ranking.GetWorkoutVolumeRankingUseCase.Output;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.user.profile.UserProfile;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public final class GetWorkoutVolumeRankingMapper {

    private static final int VOLUME_SCALE = 2;

    private GetWorkoutVolumeRankingMapper() {
    }

    public static Output toOutput(PaginationResponse<UserVolume> volumes, List<UserProfile> profiles, int firstRank) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                IntStream.range(0, volumes.items().size())
                        .mapToObj(index -> {
                            UserVolume volume = volumes.items().get(index);
                            UserProfile profile = requireNonNull(profileByUserId.get(volume.userId()));
                            return new Output.User(
                                    firstRank + index,
                                    profile.getUserId(),
                                    profile.getNickname(),
                                    profile.getProfileImageUrl(),
                                    volume.volume().setScale(VOLUME_SCALE, RoundingMode.HALF_UP));
                        })
                        .toList(),
                volumes.hasNext());
    }
}
