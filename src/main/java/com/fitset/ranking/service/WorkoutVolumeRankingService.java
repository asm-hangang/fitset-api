package com.fitset.ranking.service;

import com.fitset.common.page.PageQuery;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.ranking.dao.WorkoutVolumeRankingDao;
import com.fitset.ranking.domain.MyVolumeRank;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.ranking.domain.VolumeRank;
import com.fitset.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.user.component.UserProfileReader;
import com.fitset.user.domain.UserProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutVolumeRankingService {

    private final WorkoutVolumeRankingDao workoutVolumeRankingDao;
    private final UserProfileReader userProfileReader;

    public PaginationResponse<WorkoutVolumeRankingResponse> getWorkoutVolumeRanking(
            RankingPeriod period,
            int page,
            int limit
    ) {
        PageQuery pageQuery = PageQuery.of(page, limit);
        RankingWindow window = RankingWindow.of(period, Instant.now());
        PaginationResponse<UserVolume> volumes = workoutVolumeRankingDao.findPage(window, pageQuery);
        List<UserProfile> profiles =
                userProfileReader.readAllByUserIds(volumes.items().stream().map(UserVolume::userId).toList());

        return new PaginationResponse<>(
                VolumeRank.ofAll(volumes.items(), profiles, firstRankOf(pageQuery)).stream()
                        .map(WorkoutVolumeRankingResponse::of)
                        .toList(),
                volumes.hasNext());
    }

    public MyVolumeRank getMyWorkoutVolumeRank(UUID loginUserId, RankingPeriod period) {
        RankingWindow window = RankingWindow.of(period, Instant.now());
        BigDecimal volume = workoutVolumeRankingDao.findVolumeOwnedBy(loginUserId, window);
        int participantCount = workoutVolumeRankingDao.countParticipants(window);
        if (volume == null) {
            return MyVolumeRank.unranked(participantCount);
        }

        return new MyVolumeRank(
                workoutVolumeRankingDao.countAhead(loginUserId, volume, window) + 1, volume, participantCount);
    }

    private int firstRankOf(PageQuery pageQuery) {
        return pageQuery.page() * pageQuery.limit() + 1;
    }
}
