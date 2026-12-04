package com.fitset.core.ranking.service;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.core.ranking.domain.UserDuration;
import com.fitset.core.ranking.domain.UserVolume;
import com.fitset.core.ranking.repository.RankingBoardRedisRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RankingBoardService {

    private final RankingBoardRedisRepository rankingBoardRedisRepository;

    public Optional<Slice<UserVolume>> findVolumePage(
            RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_VOLUME, window, audience, pageQuery)
                .map(entries -> entries.map(UserVolume::from));
    }

    public Optional<Slice<UserDuration>> findDurationPage(
            RankingWindow window, RankingAudience audience, PageQuery pageQuery) {
        return rankingBoardRedisRepository
                .findPage(RankingBoard.WORKOUT_DURATION, window, audience, pageQuery)
                .map(entries -> entries.map(UserDuration::from));
    }

    public Optional<RankingStanding> findStanding(
            RankingBoard board, RankingWindow window, RankingAudience audience, UUID userId) {
        return rankingBoardRedisRepository.findStanding(board, window, audience, userId);
    }

    public void save(RankingBoard board, RankingWindow window, UUID userId, @Nullable Long score) {
        rankingBoardRedisRepository.save(board, window, userId, score);
    }

    public void replaceAll(RankingBoard board, RankingWindow window, List<RankingEntry> entries) {
        rankingBoardRedisRepository.replaceAll(board, window, entries);
    }
}
