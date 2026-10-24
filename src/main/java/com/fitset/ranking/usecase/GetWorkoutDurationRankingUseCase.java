package com.fitset.ranking.usecase;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserDuration;
import com.fitset.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.ranking.service.RankingService;
import com.fitset.ranking.usecase.output.WorkoutDurationRankOutput;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetWorkoutDurationRankingUseCase {

    private final WorkoutDurationRankingQueryDslRepository workoutDurationRankingQueryDslRepository;
    private final UserProfileRepository userProfileRepository;
    private final RankingService rankingService;

    public record Input(
            UUID loginUserId,
            RankingPeriod period,
            RankingScope scope,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<WorkoutDurationRankOutput> items,
            boolean hasNext
    ) {

        static Output of(PaginationResponse<UserDuration> durations, List<UserProfile> profiles, int firstRank) {
            return new Output(WorkoutDurationRankOutput.ofAll(durations.items(), profiles, firstRank), durations.hasNext());
        }
    }

    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        PaginationResponse<UserDuration> durations = workoutDurationRankingQueryDslRepository.findPage(
                RankingWindow.of(input.period(), Instant.now()),
                rankingService.audienceOf(input.scope(), input.loginUserId()),
                pageQuery);

        return Output.of(
                durations,
                userProfileRepository.findAllByUserIdIn(durations.items().stream().map(UserDuration::userId).toList()),
                pageQuery.firstRank());
    }
}
