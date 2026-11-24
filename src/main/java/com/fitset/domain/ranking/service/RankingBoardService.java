package com.fitset.domain.ranking.service;

import com.fitset.domain.ranking.domain.RankingBoard;
import com.fitset.domain.ranking.domain.RankingEntry;
import com.fitset.domain.ranking.domain.RankingWindow;
import com.fitset.domain.ranking.domain.UserDuration;
import com.fitset.domain.ranking.domain.UserVolume;
import com.fitset.domain.ranking.repository.RankingBoardRedisRepository;
import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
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
public class RankingBoardService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingBoardRedisRepository rankingBoardRedisRepository;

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
}
