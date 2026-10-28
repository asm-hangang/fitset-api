package com.fitset.api.ranking.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.ranking.GetWorkoutDurationRankingUseCase.Output;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public final class GetWorkoutDurationRankingMapper {

    private GetWorkoutDurationRankingMapper() {
    }

    public static Output toOutput(PaginationResponse<UserDuration> durations, List<UserProfile> profiles, int firstRank) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                IntStream.range(0, durations.items().size())
                        .mapToObj(index -> {
                            UserDuration duration = durations.items().get(index);
                            UserProfile profile = requireNonNull(profileByUserId.get(duration.userId()));
                            return new Output.User(
                                    firstRank + index,
                                    profile.getUserId(),
                                    profile.getNickname(),
                                    profile.getProfileImageUrl(),
                                    duration.duration());
                        })
                        .toList(),
                durations.hasNext());
    }
}
