package com.fitset.ranking.usecase;

import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.ranking.service.RankingService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetMyWorkoutDurationRankUseCase {

    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final RankingService rankingService;

    public record Input(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope
    ) {
    }

    public record Output(
            Integer rank,
            int duration,
            int participantCount
    ) {

        static Output of(int rank, long duration, int participantCount) {
            return new Output(rank, (int) duration, participantCount);
        }

        static Output unranked(int participantCount) {
            return new Output(null, 0, participantCount);
        }
    }

    public Output execute(Input input) {
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingService.audienceOf(input.scope(), input.loginUserId());
        Long duration = workoutDurationRankingQueryDslRepository.findDurationOwnedBy(input.loginUserId(), window);
        int participantCount = workoutDurationRankingQueryDslRepository.countParticipants(window, audience);
        if (duration == null) {
            return Output.unranked(participantCount);
        }

        return Output.of(
                workoutDurationRankingQueryDslRepository.countAhead(input.loginUserId(), duration, window, audience) + 1,
                duration,
                participantCount);
    }
}
