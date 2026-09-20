package com.fitset.ranking.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.common.page.PageSlice;
import com.fitset.ranking.domain.MyVolumeRank;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.VolumeRank;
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
    @GetMapping(path = "/rankings/workout-volume", version = "1")
    public PaginationResponse<WorkoutVolumeRankingResponse> getWorkoutVolumeRanking(
            // 남의 닉네임·프로필을 내보내는 응답이라 로그인한 사용자에게만 연다. 401 은 이 인자의 리졸버가 낸다.
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        PageSlice<VolumeRank> slice = workoutVolumeRankingService.getWorkoutVolumeRanking(period, page, limit);

        return PaginationResponse.of(slice.map(WorkoutVolumeRankingResponse::of));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/rankings/workout-volume/me", version = "1")
    public MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            @LoginUser UUID loginUserId,
            @RequestParam RankingPeriod period
    ) {
        MyVolumeRank myVolumeRank = workoutVolumeRankingService.getMyWorkoutVolumeRank(loginUserId, period);

        return MyWorkoutVolumeRankResponse.of(myVolumeRank);
    }
}
