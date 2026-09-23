package com.fitset.ranking.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.dao.WorkoutVolumeRankingDao;
import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutVolumeRankingService {

    private final WorkoutVolumeRankingDao workoutVolumeRankingDao;
    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;

    public PaginationResponse<WorkoutVolumeRankingResponse> getWorkoutVolumeRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            int page,
            int limit
    ) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        RankingWindow window = RankingWindow.of(period, Instant.now());
        PaginationResponse<UserVolume> volumes = workoutVolumeRankingDao.findPage(
                window, audienceOf(scope, loginUserId), pageQuery);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(
                volumes.items().stream().map(UserVolume::userId).toList());

        return new PaginationResponse<>(
                WorkoutVolumeRankingResponse.ofAll(volumes.items(), profiles, firstRankOf(pageQuery)),
                volumes.hasNext());
    }

    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        BigDecimal volume = workoutVolumeRankingDao.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingDao.countParticipants(window, audience);
        if (volume == null) {
            return MyWorkoutVolumeRankResponse.unranked(participantCount);
        }

        return MyWorkoutVolumeRankResponse.of(
                workoutVolumeRankingDao.countAhead(loginUserId, volume, window, audience) + 1,
                volume,
                participantCount);
    }

    private RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }

        return RankingAudience.followingOf(loginUserId, followRepository.findFolloweeIdsByFollowerId(loginUserId));
    }

    private int firstRankOf(PageQuery pageQuery) {
        return pageQuery.page() * pageQuery.limit() + 1;
    }
}
