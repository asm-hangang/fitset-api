package com.fitset.core.ranking.facade;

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
import com.fitset.core.ranking.service.RankingBoardService;
import com.fitset.core.ranking.service.RankingService;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RankingFacade {

    private final RankingService rankingService;
    private final RankingBoardService rankingBoardService;
    private final FollowService followService;
    private final ProfileService profileService;

    public WorkoutVolumeRankingResponse getWorkoutVolumeRanking(
            UUID loginUserId, RankingPeriod period, RankingScope scope, PageQuery pageQuery) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        RankingAudience audience = audienceOf(scope, loginUserId);
        Slice<UserVolume> volumes = readVolumePage(window, audience, pageQuery);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(volumeUserIdsOf(volumes));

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
        List<UserProfile> profiles = profileService.getProfilesByUserIds(durationUserIdsOf(durations));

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
        List<UUID> followeeIds = followService.findFolloweeIdsByFollowerId(loginUserId);

        return RankingAudience.followingOf(loginUserId, followeeIds);
    }

    private Slice<UserVolume> readVolumePage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardService
                .findVolumePage(window, audience, pageQuery)
                .orElseGet(() -> rankingService.getVolumePage(window, audience, pageQuery));
    }

    private RankingStanding readVolumeStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        return rankingBoardService
                .findStanding(RankingBoard.WORKOUT_VOLUME, window, audience, loginUserId)
                .orElseGet(() -> rankingService.getVolumeStanding(loginUserId, window, audience));
    }

    private Slice<UserDuration> readDurationPage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardService
                .findDurationPage(window, audience, pageQuery)
                .orElseGet(() -> rankingService.getDurationPage(window, audience, pageQuery));
    }

    private RankingStanding readDurationStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        return rankingBoardService
                .findStanding(RankingBoard.WORKOUT_DURATION, window, audience, loginUserId)
                .orElseGet(() -> rankingService.getDurationStanding(loginUserId, window, audience));
    }

    private void updateBoard(UUID userId, RankingWindow window) {
        @Nullable Long volumeScore = rankingService.findVolumeScore(userId, window);
        @Nullable Long durationScore = rankingService.findDurationScore(userId, window);

        rankingBoardService.save(RankingBoard.WORKOUT_VOLUME, window, userId, volumeScore);
        rankingBoardService.save(RankingBoard.WORKOUT_DURATION, window, userId, durationScore);
    }

    private void rebuildBoard(RankingWindow window) {
        List<RankingEntry> volumeEntries = rankingService.findAllVolumeEntries(window);
        List<RankingEntry> durationEntries = rankingService.findAllDurationEntries(window);

        rankingBoardService.replaceAll(RankingBoard.WORKOUT_VOLUME, window, volumeEntries);
        rankingBoardService.replaceAll(RankingBoard.WORKOUT_DURATION, window, durationEntries);
    }

    private static List<UUID> volumeUserIdsOf(Slice<UserVolume> volumes) {
        return volumes.getContent().stream().map(UserVolume::userId).toList();
    }

    private static List<UUID> durationUserIdsOf(Slice<UserDuration> durations) {
        return durations.getContent().stream().map(UserDuration::userId).toList();
    }
}
