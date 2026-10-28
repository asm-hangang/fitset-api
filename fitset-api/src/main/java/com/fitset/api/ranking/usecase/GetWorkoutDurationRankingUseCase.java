package com.fitset.api.ranking.usecase;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.api.ranking.usecase.output.WorkoutDurationRankOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.ranking.repository.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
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
    private final RankingAudienceService rankingAudienceService;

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
                rankingAudienceService.audienceOf(input.scope(), input.loginUserId()),
                pageQuery);

        return Output.of(
                durations,
                userProfileRepository.findAllByUserIdIn(durations.items().stream().map(UserDuration::userId).toList()),
                pageQuery.firstRank());
    }
}
