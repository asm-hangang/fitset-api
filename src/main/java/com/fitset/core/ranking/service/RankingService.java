package com.fitset.core.ranking.service;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RankingService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;

    @Transactional(readOnly = true)
    public Slice<UserVolume> getVolumePage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return workoutVolumeRankingQueryDslRepository.findPage(window, audience, pageQuery);
    }

    @Transactional(readOnly = true)
    public RankingStanding getVolumeStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutVolumeRankingQueryDslRepository.countAhead(loginUserId, volume, window, audience);

        return RankingStanding.ranked(UserVolume.scoreOf(volume), aheadCount + 1, participantCount);
    }

    @Transactional(readOnly = true)
    public Slice<UserDuration> getDurationPage(RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return workoutDurationRankingQueryDslRepository.findPage(window, audience, pageQuery);
    }

    @Transactional(readOnly = true)
    public RankingStanding getDurationStanding(UUID loginUserId, RankingWindow window, RankingAudience audience) {
        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(loginUserId, window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return RankingStanding.unranked(participantCount);
        }

        int aheadCount = workoutDurationRankingQueryDslRepository.countAhead(loginUserId, duration, window, audience);

        return RankingStanding.ranked(duration, aheadCount + 1, participantCount);
    }

    @Transactional(readOnly = true)
    public @Nullable Long findVolumeScore(UUID userId, RankingWindow window) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(userId, window);

        return volume == null ? null : UserVolume.scoreOf(volume);
    }

    @Transactional(readOnly = true)
    public @Nullable Long findDurationScore(UUID userId, RankingWindow window) {
        return workoutDurationRankingQueryDslRepository.findDurationOwnedBy(userId, window);
    }

    @Transactional(readOnly = true)
    public List<RankingEntry> findAllVolumeEntries(RankingWindow window) {
        return toVolumeEntries(workoutVolumeRankingQueryDslRepository.findAll(window));
    }

    @Transactional(readOnly = true)
    public List<RankingEntry> findAllDurationEntries(RankingWindow window) {
        return toDurationEntries(workoutDurationRankingQueryDslRepository.findAll(window));
    }

    private static List<RankingEntry> toVolumeEntries(List<UserVolume> volumes) {
        return volumes.stream().map(UserVolume::toEntry).toList();
    }

    private static List<RankingEntry> toDurationEntries(List<UserDuration> durations) {
        return durations.stream().map(UserDuration::toEntry).toList();
    }
}
