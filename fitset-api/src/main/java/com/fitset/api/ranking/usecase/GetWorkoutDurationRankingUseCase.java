package com.fitset.api.ranking.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.ranking.service.RankingAudienceService;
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
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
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

    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        PaginationResponse<UserDuration> durations = workoutDurationRankingQueryDslRepository.findPage(
                RankingWindow.of(input.period(), Instant.now()),
                rankingAudienceService.audienceOf(input.scope(), input.loginUserId()),
                pageQuery);
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(
                        durations.items().stream().map(UserDuration::userId).toList())
                .stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                IntStream.range(0, durations.items().size())
                        .mapToObj(index -> {
                            UserDuration duration = durations.items().get(index);
                            UserProfile profile = profileByUserId.get(duration.userId());
                            return new Output.User(
                                    pageQuery.firstRank() + index,
                                    profile.getUserId(),
                                    profile.getNickname(),
                                    profile.getProfileImageUrl(),
                                    duration.duration());
                        })
                        .toList(),
                durations.hasNext());
    }
}
