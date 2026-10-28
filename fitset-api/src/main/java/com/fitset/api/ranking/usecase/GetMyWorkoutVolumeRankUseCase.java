package com.fitset.api.ranking.usecase;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetMyWorkoutVolumeRankUseCase {

    private static final int VOLUME_SCALE = 2;

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final RankingAudienceService rankingAudienceService;

    public record Input(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
    }

    public record Output(
            Integer rank,
            BigDecimal volume,
            int participantCount
    ) {
    }

    public Output execute(Input input) {
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(input.scope(), input.loginUserId());
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(input.loginUserId(), window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            BigDecimal unrankedVolume = BigDecimal.ZERO.setScale(VOLUME_SCALE, RoundingMode.HALF_UP);
            return new Output(null, unrankedVolume, participantCount);
        }
        int rank = workoutVolumeRankingQueryDslRepository.countAhead(input.loginUserId(), volume, window, audience) + 1;
        BigDecimal scaledVolume = volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP);

        return new Output(
                rank,
                scaledVolume,
                participantCount);
    }
}
