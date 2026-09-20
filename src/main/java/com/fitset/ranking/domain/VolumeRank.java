package com.fitset.ranking.domain;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

public record VolumeRank(
        int rank,
        UserProfile profile,
        BigDecimal volume
) {

    // 동점이어도 순위를 묶지 않고 순번을 준다. 정렬은 조회가 volume DESC, userId ASC 로 고정해 페이지를 넘겨도 어긋나지 않는다.
    public static List<VolumeRank> ofAll(List<UserVolume> volumes, Collection<UserProfile> profiles, int firstRank) {
        Map<UUID, UserProfile> profilesByUserId = profiles.stream().collect(toMap(UserProfile::userId, identity()));

        return IntStream.range(0, volumes.size())
                .mapToObj(index -> of(volumes.get(index), profilesByUserId, firstRank + index))
                .toList();
    }

    private static VolumeRank of(UserVolume volume, Map<UUID, UserProfile> profilesByUserId, int rank) {
        return new VolumeRank(rank, profilesByUserId.get(volume.userId()), volume.volume());
    }
}
