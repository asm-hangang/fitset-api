package com.fitset.ranking.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.dao.WorkoutDurationRankingDao;
import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserDuration;
import com.fitset.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutDurationRankingService {

    private final WorkoutDurationRankingDao workoutDurationRankingDao;
    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;

    public PaginationResponse<WorkoutDurationRankingResponse> getWorkoutDurationRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            int page,
            int limit
    ) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        RankingWindow window = RankingWindow.of(period, Instant.now());
        PaginationResponse<UserDuration> durations = workoutDurationRankingDao.findPage(
                window, audienceOf(scope, loginUserId), pageQuery);

        return new PaginationResponse<>(
                WorkoutDurationRankingResponse.ofAll(
                        durations.items(),
                        userProfileRepository.findAllByUserIdIn(
                                durations.items().stream().map(UserDuration::userId).toList()),
                        pageQuery.page() * pageQuery.limit() + 1),
                durations.hasNext());
    }

    public MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        Long duration = workoutDurationRankingDao.findDurationOwnedBy(loginUserId, window);
        int participantCount = workoutDurationRankingDao.countParticipants(window, audience);
        if (duration == null) {
            return MyWorkoutDurationRankResponse.unranked(participantCount);
        }

        return MyWorkoutDurationRankResponse.of(
                workoutDurationRankingDao.countAhead(loginUserId, duration, window, audience) + 1,
                duration,
                participantCount);
    }

    private RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }

        return RankingAudience.followingOf(loginUserId, followRepository.findFolloweeIdsByFollowerId(loginUserId));
    }
}
