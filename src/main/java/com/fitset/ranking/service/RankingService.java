package com.fitset.ranking.service;

import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.social.repository.FollowRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final FollowRepository followRepository;

    public RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }

        return RankingAudience.followingOf(loginUserId, followRepository.findFolloweeIdsByFollowerId(loginUserId));
    }
}
