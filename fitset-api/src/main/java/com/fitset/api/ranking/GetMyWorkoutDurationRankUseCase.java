package com.fitset.api.ranking;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetMyWorkoutDurationRankUseCase {

    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingAudienceService rankingAudienceService;

    public record Input(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
    }

    public record Output(
            @Nullable Integer rank,
            int duration,
            int participantCount
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(input.scope(), input.loginUserId());

        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(input.loginUserId(), window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return new Output(null, 0, participantCount);
        }

        int rank = rankOf(input.loginUserId(), duration, window, audience);

        return new Output(
                rank,
                duration.intValue(),
                participantCount);
    }

    private int rankOf(UUID loginUserId, Long duration, RankingWindow window, RankingAudience audience) {
        return workoutDurationRankingQueryDslRepository.countAhead(loginUserId, duration, window, audience) + 1;
    }
}
