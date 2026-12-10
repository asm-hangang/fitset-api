package com.fitset.core.ranking.service;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingPeriod;
import com.fitset.core.ranking.domain.RankingScope;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.core.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.core.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.core.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.core.ranking.repository.RankingBoardRedisRepository;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingBoardRedisRepository rankingBoardRedisRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

    public WorkoutVolumeRankingResponse getWorkoutVolumeRanking(
            UUID loginUserId, RankingPeriod period, RankingScope scope, PageQuery pageQuery) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        Slice<UserVolume> volumes = readVolumePage(window, audience, pageQuery);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(volumeUserIdsOf(volumes));

        return WorkoutVolumeRankingResponse.of(volumes, profiles, pageQuery.firstRank());
    }

    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            UUID loginUserId, RankingPeriod period, RankingScope scope) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        RankingStanding standing = readVolumeStanding(loginUserId, window, audience);

        return MyWorkoutVolumeRankResponse.from(standing);
    }

    public WorkoutDurationRankingResponse getWorkoutDurationRanking(
            UUID loginUserId, RankingPeriod period, RankingScope scope, PageQuery pageQuery) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        Slice<UserDuration> durations = readDurationPage(window, audience, pageQuery);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(durationUserIdsOf(durations));

        return WorkoutDurationRankingResponse.of(durations, profiles, pageQuery.firstRank());
    }

    public MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            UUID loginUserId, RankingPeriod period, RankingScope scope) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        RankingStanding standing = readDurationStanding(loginUserId, window, audience);

        return MyWorkoutDurationRankResponse.from(standing);
    }

    public void updateBoards(UUID userId) {
        for (RankingWindow window : RankingWindow.allOf(Instant.now())) {
            updateBoard(userId, window);
        }
    }

    public void rebuildBoards() {
        for (RankingWindow window : RankingWindow.allOf(Instant.now())) {
            rebuildBoard(window);
        }
    }

    private RankingAudience audienceOf(RankingScope scope, UUID loginUserId) {
        if (scope == RankingScope.ALL) {
            return RankingAudience.everyone();
        }

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);

        return RankingAudience.followingOf(loginUserId, followeeIds);
    }

    private Slice<UserVolume> readVolumePage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_VOLUME, window, audience, pageQuery)
                .map(entries -> entries.map(UserVolume::from))
                .orElseGet(() -> workoutVolumeRankingQueryDslRepository.findPage(window, audience, pageQuery));
    }

    private Slice<UserDuration> readDurationPage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_DURATION, window, audience, pageQuery)
                .map(entries -> entries.map(UserDuration::from))
                .orElseGet(() -> workoutDurationRankingQueryDslRepository.findPage(window, audience, pageQuery));
    }

    private RankingStanding readVolumeStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        return rankingBoardRedisRepository
                .findStanding(RankingBoard.WORKOUT_VOLUME, window, audience, loginUserId)
                .orElseGet(() -> countVolumeStanding(loginUserId, window, audience));
    }

    private RankingStanding readDurationStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        return rankingBoardRedisRepository
                .findStanding(RankingBoard.WORKOUT_DURATION, window, audience, loginUserId)
                .orElseGet(() -> countDurationStanding(loginUserId, window, audience));
    }

    private RankingStanding countVolumeStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutVolumeRankingQueryDslRepository.countAhead(loginUserId, volume, window, audience);

        return RankingStanding.ranked(UserVolume.scoreOf(volume), aheadCount + 1, participantCount);
    }

    private RankingStanding countDurationStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutDurationRankingQueryDslRepository.countAhead(loginUserId, duration, window, audience);

        return RankingStanding.ranked(duration, aheadCount + 1, participantCount);
    }

    private void updateBoard(UUID userId, RankingWindow window) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(userId, window);
        @Nullable Long volumeScore = volume == null ? null : UserVolume.scoreOf(volume);
        @Nullable Long durationScore = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(userId, window);

        rankingBoardRedisRepository.save(RankingBoard.WORKOUT_VOLUME, window, userId, volumeScore);
        rankingBoardRedisRepository.save(RankingBoard.WORKOUT_DURATION, window, userId, durationScore);
    }

    private void rebuildBoard(RankingWindow window) {
        List<RankingEntry> volumeEntries = workoutVolumeRankingQueryDslRepository.findAll(window).stream()
                .map(UserVolume::toEntry)
                .toList();
        List<RankingEntry> durationEntries = workoutDurationRankingQueryDslRepository.findAll(window).stream()
                .map(UserDuration::toEntry)
                .toList();

        rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_VOLUME, window, volumeEntries);
        rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_DURATION, window, durationEntries);
    }

    private static List<UUID> volumeUserIdsOf(Slice<UserVolume> volumes) {
        return volumes.getContent().stream().map(UserVolume::userId).toList();
    }

    private static List<UUID> durationUserIdsOf(Slice<UserDuration> durations) {
        return durations.getContent().stream().map(UserDuration::userId).toList();
    }
}
