package com.fitset.core.ranking.service;

import com.fitset.core.ranking.cache.RedisRankingBoardCache;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RankingBoardService {

    private final MeterRegistry meterRegistry;
    private final Clock clock;
    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RedisRankingBoardCache redisRankingBoardCache;

    public void updateUserRankings(UUID userId) {
        for (RankingWindow window : RankingWindow.allOf(clock.instant())) {
            updateBoard(userId, window);
        }
    }

    public void rebuildBoards() {
        meterRegistry.timer("fitset.ranking.rebuild").record(() -> {
            for (RankingWindow window : RankingWindow.allOf(clock.instant())) {
                rebuildBoard(window);
            }
        });
    }

    private void updateBoard(UUID userId, RankingWindow window) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(userId, window);
        @Nullable Long volumeScore = volume == null ? null : UserVolume.scoreOf(volume);
        @Nullable Long durationScore = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(userId, window);

        redisRankingBoardCache.save(RankingBoard.WORKOUT_VOLUME, window, userId, volumeScore);
        redisRankingBoardCache.save(RankingBoard.WORKOUT_DURATION, window, userId, durationScore);
    }

    private void rebuildBoard(RankingWindow window) {
        List<RankingEntry> volumeEntries = workoutVolumeRankingQueryDslRepository.findAll(window).stream()
                .map(UserVolume::toEntry)
                .toList();
        List<RankingEntry> durationEntries = workoutDurationRankingQueryDslRepository.findAll(window).stream()
                .map(UserDuration::toEntry)
                .toList();

        redisRankingBoardCache.replaceAll(RankingBoard.WORKOUT_VOLUME, window, volumeEntries);
        redisRankingBoardCache.replaceAll(RankingBoard.WORKOUT_DURATION, window, durationEntries);
    }
}
