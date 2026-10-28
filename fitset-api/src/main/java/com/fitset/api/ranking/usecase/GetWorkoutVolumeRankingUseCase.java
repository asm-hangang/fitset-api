package com.fitset.api.ranking.usecase;

import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.api.ranking.usecase.mapper.GetWorkoutVolumeRankingMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.UserVolume;
import com.fitset.core.domain.ranking.repository.WorkoutVolumeRankingQueryDslRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.math.BigDecimal;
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
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                int rank,
                UUID userId,
                String nickname,
                String profileImageUrl,
                BigDecimal volume
        ) {
        }
    }

    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(input.scope(), input.loginUserId());
        PaginationResponse<UserVolume> volumes = workoutVolumeRankingQueryDslRepository.findPage(
                window,
                audience,
                pageQuery);
        List<UUID> userIds = volumes.items().stream().map(UserVolume::userId).toList();
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return GetWorkoutVolumeRankingMapper.toOutput(volumes, profiles, pageQuery.firstRank());
    }
}
