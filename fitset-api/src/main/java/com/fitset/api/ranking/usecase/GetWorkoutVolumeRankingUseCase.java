package com.fitset.api.ranking.usecase;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.api.ranking.usecase.output.WorkoutVolumeRankOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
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
public class GetWorkoutVolumeRankingUseCase {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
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
            List<WorkoutVolumeRankOutput> items,
            boolean hasNext
    ) {

        static Output of(PaginationResponse<UserVolume> volumes, List<UserProfile> profiles, int firstRank) {
            return new Output(WorkoutVolumeRankOutput.ofAll(volumes.items(), profiles, firstRank), volumes.hasNext());
        }
    }

    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        PaginationResponse<UserVolume> volumes = workoutVolumeRankingQueryDslRepository.findPage(
                RankingWindow.of(input.period(), Instant.now()),
                rankingAudienceService.audienceOf(input.scope(), input.loginUserId()),
                pageQuery);

        return Output.of(
                volumes,
                userProfileRepository.findAllByUserIdIn(volumes.items().stream().map(UserVolume::userId).toList()),
                pageQuery.firstRank());
    }
}
