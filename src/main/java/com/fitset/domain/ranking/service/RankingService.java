package com.fitset.domain.ranking.service;

import com.fitset.api.dto.MyWorkoutDurationRankResponse;
import com.fitset.api.dto.MyWorkoutVolumeRankResponse;
import com.fitset.api.dto.WorkoutDurationRankingResponse;
import com.fitset.api.dto.WorkoutVolumeRankingResponse;
import com.fitset.domain.ranking.domain.RankingAudience;
import com.fitset.domain.ranking.domain.RankingBoard;
import com.fitset.domain.ranking.domain.RankingEntry;
import com.fitset.domain.ranking.domain.RankingPeriod;
import com.fitset.domain.ranking.domain.RankingScope;
import com.fitset.domain.ranking.domain.RankingStanding;
import com.fitset.domain.ranking.domain.RankingWindow;
import com.fitset.domain.ranking.domain.UserDuration;
import com.fitset.domain.ranking.domain.UserVolume;
import com.fitset.domain.ranking.repository.RankingBoardRedisRepository;
import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.common.PaginationResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingBoardRedisRepository rankingBoardRedisRepository;
    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;

    @Transactional(readOnly = true)
    public WorkoutVolumeRankingResponse getWorkoutVolumeRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            PageQuery pageQuery
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);

        PaginationResponse<UserVolume> volumes = rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_VOLUME, window, audience, pageQuery)
                .map(entries -> entries.map(UserVolume::from))
                .orElseGet(() -> workoutVolumeRankingQueryDslRepository.findPage(window, audience, pageQuery));

        List<UUID> userIds = volumes.items().stream().map(UserVolume::userId).toList();
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return WorkoutVolumeRankingResponse.of(volumes, profiles, pageQuery.firstRank());
    }

    @Transactional(readOnly = true)
    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);

        RankingStanding standing = rankingBoardRedisRepository
                .findStanding(RankingBoard.WORKOUT_VOLUME, window, audience, loginUserId)
                .orElseGet(() -> volumeStandingOf(loginUserId, window, audience));

        return MyWorkoutVolumeRankResponse.from(standing);
    }

    @Transactional(readOnly = true)
    public WorkoutDurationRankingResponse getWorkoutDurationRanking(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            PageQuery pageQuery
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);

        PaginationResponse<UserDuration> durations = rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_DURATION, window, audience, pageQuery)
                .map(entries -> entries.map(UserDuration::from))
                .orElseGet(() -> workoutDurationRankingQueryDslRepository.findPage(window, audience, pageQuery));

        List<UUID> userIds = durations.items().stream().map(UserDuration::userId).toList();
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return WorkoutDurationRankingResponse.of(durations, profiles, pageQuery.firstRank());
    }

    @Transactional(readOnly = true)
    public MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);

        RankingStanding standing = rankingBoardRedisRepository
                .findStanding(RankingBoard.WORKOUT_DURATION, window, audience, loginUserId)
                .orElseGet(() -> durationStandingOf(loginUserId, window, audience));

        return MyWorkoutDurationRankResponse.from(standing);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void updateBoards(UUID userId) {
        RankingWindow.allOf(Instant.now()).forEach(window -> {
            BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(userId, window);
            Long volumeScore = volume == null ? null : UserVolume.scoreOf(volume);
            Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(userId, window);

            rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_VOLUME, window, userId, volumeScore);
            rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_DURATION, window, userId, duration);
        });
    }

    @Transactional(readOnly = true)
    public void rebuildBoards() {
        RankingWindow.allOf(Instant.now()).forEach(window -> {
            List<RankingEntry> volumeEntries = workoutVolumeRankingQueryDslRepository.findAll(window).stream()
                    .map(UserVolume::toEntry)
                    .toList();
            List<RankingEntry> durationEntries = workoutDurationRankingQueryDslRepository.findAll(window).stream()
                    .map(UserDuration::toEntry)
                    .toList();

            rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_VOLUME, window, volumeEntries);
            rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_DURATION, window, durationEntries);
        });
    }

    private RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);

        return RankingAudience.followingOf(loginUserId, followeeIds);
    }

    private RankingStanding volumeStandingOf(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutVolumeRankingQueryDslRepository.countAhead(loginUserId, volume, window, audience);

        return RankingStanding.ranked(UserVolume.scoreOf(volume), aheadCount + 1, participantCount);
    }

    private RankingStanding durationStandingOf(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutDurationRankingQueryDslRepository.countAhead(loginUserId, duration, window, audience);

        return RankingStanding.ranked(duration, aheadCount + 1, participantCount);
    }
}
