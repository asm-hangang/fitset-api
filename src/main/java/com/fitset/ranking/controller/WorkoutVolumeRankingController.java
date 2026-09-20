package com.fitset.ranking.controller;

import com.fitset._config.LoginUser;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.ranking.dto.WorkoutVolumeRankingResponse;
import com.fitset.ranking.service.WorkoutVolumeRankingService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WorkoutVolumeRankingController implements WorkoutVolumeRankingApi {

    private final WorkoutVolumeRankingService workoutVolumeRankingService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume")
    public PaginationResponse<WorkoutVolumeRankingResponse> getWorkoutVolumeRanking(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return workoutVolumeRankingService.getWorkoutVolumeRanking(period, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/rankings/workout-volume/me")
    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period
    ) {
        return workoutVolumeRankingService.getMyWorkoutVolumeRank(loginUserId, period);
    }
}
