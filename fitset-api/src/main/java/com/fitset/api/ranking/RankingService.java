package com.fitset.api.ranking;

import com.fitset.api.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.api.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.api.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.api.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.ranking.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final UserProfileRepository userProfileRepository;
    private final RankingAudienceService rankingAudienceService;

    @Transactional(readOnly = true)
    public WorkoutVolumeRankingResponse getWorkoutVolumeRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            int page,
            int limit
    ) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(scope, loginUserId);

        PaginationResponse<UserVolume> volumes = workoutVolumeRankingQueryDslRepository.findPage(
                window,
                audience,
                pageQuery);

        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(volumeUserIdsOf(volumes));

        return WorkoutVolumeRankingResponse.of(volumes, profiles, pageQuery.firstRank());
    }

    @Transactional(readOnly = true)
    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(scope, loginUserId);

        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            return MyWorkoutVolumeRankResponse.unranked(participantCount);
        }

        int rank = volumeRankOf(loginUserId, volume, window, audience);

        return MyWorkoutVolumeRankResponse.of(rank, volume, participantCount);
    }

    @Transactional(readOnly = true)
    public WorkoutDurationRankingResponse getWorkoutDurationRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            int page,
            int limit
    ) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(scope, loginUserId);

        PaginationResponse<UserDuration> durations = workoutDurationRankingQueryDslRepository.findPage(
                window,
                audience,
                pageQuery);

        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(durationUserIdsOf(durations));

        return WorkoutDurationRankingResponse.of(durations, profiles, pageQuery.firstRank());
    }

    @Transactional(readOnly = true)
    public MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(scope, loginUserId);

        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return MyWorkoutDurationRankResponse.unranked(participantCount);
        }

        int rank = durationRankOf(loginUserId, duration, window, audience);

        return new MyWorkoutDurationRankResponse(rank, duration.intValue(), participantCount);
    }

    private List<UUID> volumeUserIdsOf(PaginationResponse<UserVolume> volumes) {
        return volumes.items().stream().map(UserVolume::userId).toList();
    }

    private List<UUID> durationUserIdsOf(PaginationResponse<UserDuration> durations) {
        return durations.items().stream().map(UserDuration::userId).toList();
    }

    private int volumeRankOf(UUID loginUserId, BigDecimal volume, RankingWindow window, RankingAudience audience) {
        return workoutVolumeRankingQueryDslRepository.countAhead(loginUserId, volume, window, audience) + 1;
    }

    private int durationRankOf(UUID loginUserId, Long duration, RankingWindow window, RankingAudience audience) {
        return workoutDurationRankingQueryDslRepository.countAhead(loginUserId, duration, window, audience) + 1;
    }
}
