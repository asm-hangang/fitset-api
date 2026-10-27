package com.fitset.api.ranking.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.ranking.usecase.GetMyWorkoutDurationRankUseCase;
import com.fitset.api.ranking.usecase.GetMyWorkoutVolumeRankUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutDurationRankingUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutVolumeRankingUseCase;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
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

    private final GetWorkoutVolumeRankingUseCase getWorkoutVolumeRankingUseCase;
    private final GetMyWorkoutVolumeRankUseCase getMyWorkoutVolumeRankUseCase;
    private final GetWorkoutDurationRankingUseCase getWorkoutDurationRankingUseCase;
    private final GetMyWorkoutDurationRankUseCase getMyWorkoutDurationRankUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume")
    public GetWorkoutVolumeRankingUseCase.Output getWorkoutVolumeRanking(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getWorkoutVolumeRankingUseCase.execute(
                new GetWorkoutVolumeRankingUseCase.Input(loginUserId, period, scope, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume/me")
    public GetMyWorkoutVolumeRankUseCase.Output getMyWorkoutVolumeRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope
    ) {
        return getMyWorkoutVolumeRankUseCase.execute(new GetMyWorkoutVolumeRankUseCase.Input(loginUserId, period, scope));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-duration")
    public GetWorkoutDurationRankingUseCase.Output getWorkoutDurationRanking(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getWorkoutDurationRankingUseCase.execute(
                new GetWorkoutDurationRankingUseCase.Input(loginUserId, period, scope, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-duration/me")
    public GetMyWorkoutDurationRankUseCase.Output getMyWorkoutDurationRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "ALL") RankingScope scope
    ) {
        return getMyWorkoutDurationRankUseCase.execute(
                new GetMyWorkoutDurationRankUseCase.Input(loginUserId, period, scope));
    }
}
