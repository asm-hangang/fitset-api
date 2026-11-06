package com.fitset.domain.ranking.service;

import com.fitset.domain.ranking.domain.RankingBoard;
import com.fitset.domain.ranking.domain.RankingEntry;
import com.fitset.domain.ranking.domain.RankingWindow;
import com.fitset.domain.ranking.domain.UserDuration;
import com.fitset.domain.ranking.domain.UserVolume;
import com.fitset.domain.ranking.repository.RankingBoardRedisRepository;
import com.fitset.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class RankingBoardService {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingBoardRedisRepository rankingBoardRedisRepository;

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void updateBoards(WorkoutChangedEvent event) {
        RankingWindow.allOf(Instant.now()).forEach(window -> {
            BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(event.userId(), window);
            Long volumeScore = volume == null ? null : UserVolume.scoreOf(volume);
            Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(event.userId(), window);

            rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_VOLUME, window, event.userId(), volumeScore);
            rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_DURATION, window, event.userId(), duration);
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
