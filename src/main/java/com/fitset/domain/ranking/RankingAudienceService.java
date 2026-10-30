package com.fitset.domain.ranking;

import com.fitset.domain.social.follow.FollowRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RankingAudienceService {

    private final FollowRepository followRepository;

    public RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);

        return RankingAudience.followingOf(loginUserId, followeeIds);
    }
}
