package com.fitset.ranking.usecase;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
import com.fitset.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.ranking.service.RankingService;
import com.fitset.ranking.usecase.output.WorkoutVolumeRankOutput;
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
public class GetWorkoutVolumeRankingUseCase {

    private final WorkoutVolumeRankingQueryDslRepository workoutVolumeRankingQueryDslRepository;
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
                rankingService.audienceOf(input.scope(), input.loginUserId()),
                pageQuery);

        return Output.of(
                volumes,
                userProfileRepository.findAllByUserIdIn(volumes.items().stream().map(UserVolume::userId).toList()),
                pageQuery.firstRank());
    }
}
