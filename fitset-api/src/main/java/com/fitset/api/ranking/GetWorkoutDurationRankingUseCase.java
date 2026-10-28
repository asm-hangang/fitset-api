package com.fitset.api.ranking;

import com.fitset.api.ranking.mapper.GetWorkoutDurationRankingMapper;
import com.fitset.api.ranking.service.RankingAudienceService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.dto.PaginationResponse;
import com.fitset.core.domain.ranking.RankingAudience;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import com.fitset.core.domain.ranking.RankingWindow;
import com.fitset.core.domain.ranking.UserDuration;
import com.fitset.core.domain.ranking.WorkoutDurationRankingQueryDslRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                int rank,
                UUID userId,
                String nickname,
                String profileImageUrl,
                int duration
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        RankingWindow window = RankingWindow.of(input.period(), Instant.now());
        RankingAudience audience = rankingAudienceService.audienceOf(input.scope(), input.loginUserId());

        PaginationResponse<UserDuration> durations = workoutDurationRankingQueryDslRepository.findPage(
                window,
                audience,
                pageQuery);

        List<UUID> userIds = userIdsOf(durations);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);

        return GetWorkoutDurationRankingMapper.toOutput(durations, profiles, pageQuery.firstRank());
    }

    private List<UUID> userIdsOf(PaginationResponse<UserDuration> durations) {
        return durations.items().stream().map(UserDuration::userId).toList();
    }
}
