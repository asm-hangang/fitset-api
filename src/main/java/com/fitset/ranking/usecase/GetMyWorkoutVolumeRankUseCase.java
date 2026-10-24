package com.fitset.ranking.usecase;

import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.ranking.service.RankingService;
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

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
    private final RankingService rankingService;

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

        private static final int VOLUME_SCALE = 2;

        static Output of(int rank, BigDecimal volume, int participantCount) {
            return new Output(rank, volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP), participantCount);
        }

        static Output unranked(int participantCount) {
            return new Output(null, BigDecimal.ZERO.setScale(VOLUME_SCALE, RoundingMode.HALF_UP), participantCount);
        }
    }

    public Output execute(Input input) {
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingService.audienceOf(input.scope(), input.loginUserId());
        BigDecimal volume = workoutVolumeRankingQueryDslRepository.findVolumeOwnedBy(input.loginUserId(), window);
        int participantCount = workoutVolumeRankingQueryDslRepository.countParticipants(window, audience);
        if (volume == null) {
            return Output.unranked(participantCount);
        }

        return Output.of(
                workoutVolumeRankingQueryDslRepository.countAhead(input.loginUserId(), volume, window, audience) + 1,
                volume,
                participantCount);
    }
}
