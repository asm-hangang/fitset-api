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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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
        RankingWindow.allOf(Instant.now()).forEach(window -> updateBoardsOf(window, event.userId()));
    }

    @Transactional(readOnly = true)
    public void rebuildBoards() {
        RankingWindow.allOf(Instant.now()).forEach(this::rebuildBoardsOf);
    }

    private void updateBoardsOf(RankingWindow window, UUID userId) {
        Long volumeScore = volumeScoreOf(userId, window);
        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(userId, window);

        rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_VOLUME, window, userId, volumeScore);
        rankingBoardRedisRepository.saveIfExists(RankingBoard.WORKOUT_DURATION, window, userId, duration);
    }

    private @Nullable Long volumeScoreOf(UUID userId, RankingWindow window) {
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(userId, window);
        return volume == null ? null : UserVolume.scoreOf(volume);
    }

    private void rebuildBoardsOf(RankingWindow window) {
        List<RankingEntry> volumeEntries = volumeEntriesOf(window);
        List<RankingEntry> durationEntries = durationEntriesOf(window);

        rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_VOLUME, window, volumeEntries);
        rankingBoardRedisRepository.replaceAll(RankingBoard.WORKOUT_DURATION, window, durationEntries);
    }

    private List<RankingEntry> volumeEntriesOf(RankingWindow window) {
        return workoutVolumeRankingQueryDslRepository.findAll(window).stream().map(UserVolume::toEntry).toList();
    }

    private List<RankingEntry> durationEntriesOf(RankingWindow window) {
        return workoutDurationRankingQueryDslRepository.findAll(window).stream().map(UserDuration::toEntry).toList();
    }
}
