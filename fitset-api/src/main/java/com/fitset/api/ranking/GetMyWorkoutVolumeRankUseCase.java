package com.fitset.api.ranking;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.WorkoutVolumeRankingQueryDslRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
            @Nullable Integer rank,
            BigDecimal volume,
            int participantCount
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(input.scope(), input.loginUserId());

        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(input.loginUserId(), window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            BigDecimal unrankedVolume = scaled(BigDecimal.ZERO);
            return new Output(null, unrankedVolume, participantCount);
        }

        int rank = rankOf(input.loginUserId(), volume, window, audience);
        BigDecimal scaledVolume = scaled(volume);

        return new Output(
                rank,
                scaledVolume,
                participantCount);
    }

    private int rankOf(UUID loginUserId, BigDecimal volume, RankingWindow window, RankingAudience audience) {
        return workoutVolumeRankingQueryDslRepository.countAhead(loginUserId, volume, window, audience) + 1;
    }

    private BigDecimal scaled(BigDecimal volume) {
        return volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP);
    }
}
