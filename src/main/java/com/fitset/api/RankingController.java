package com.fitset.api;

import com.fitset.api.dto.MyWorkoutDurationRankResponse;
import com.fitset.api.dto.MyWorkoutVolumeRankResponse;
import com.fitset.api.dto.WorkoutDurationRankingResponse;
import com.fitset.api.dto.WorkoutVolumeRankingResponse;
import com.fitset.domain.ranking.domain.RankingPeriod;
import com.fitset.domain.ranking.domain.RankingScope;
import com.fitset.domain.ranking.service.RankingService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume")
    public WorkoutVolumeRankingResponse getWorkoutVolumeRanking(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return rankingService.getWorkoutVolumeRanking(loginUserId, period, scope, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume/me")
    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope
    ) {
        return rankingService.getMyWorkoutVolumeRank(loginUserId, period, scope);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-duration")
    public WorkoutDurationRankingResponse getWorkoutDurationRanking(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return rankingService.getWorkoutDurationRanking(loginUserId, period, scope, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-duration/me")
    public MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope
    ) {
        return rankingService.getMyWorkoutDurationRank(loginUserId, period, scope);
    }
}
