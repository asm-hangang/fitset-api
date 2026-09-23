package com.fitset.ranking.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingPeriod;
import com.fitset.ranking.domain.RankingScope;
import com.fitset.ranking.dto.MyWorkoutDurationRankResponse;
import com.fitset.ranking.dto.MyWorkoutVolumeRankResponse;
import com.fitset.ranking.dto.WorkoutDurationRankingResponse;
import com.fitset.ranking.dto.WorkoutVolumeRankingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "랭킹", description = "사용자 간 운동량 순위 조회 API")
public interface RankingApi {

    @Operation(
            summary = "기간별 운동 볼륨 랭킹 조회",
            description = """
                    기간 총 볼륨(weight × reps 합)으로 줄 세워 돌려준다. scope=FOLLOWING 이면 나와 내가 팔로우한 사람만 센다. 기간은 KST 기준 이번 주(월요일 시작)·이번 달이다.
                    중량·횟수를 기록한 세트만 센다 — 맨몸·시간 종목만 한 사용자는 볼륨이 쌓이지 않아 순위에 오르지 않는다.
                    동점은 묶지 않고 순번을 준다. 정렬은 볼륨 내림차순, 같으면 userId 오름차순으로 고정한다.""")
    PaginationResponse<WorkoutVolumeRankingResponse> getWorkoutVolumeRanking(
            UUID loginUserId,
            @Parameter(description = "집계 기간 (WEEKLY · MONTHLY)", required = true) RankingPeriod period,
            @Parameter(description = "순위를 매길 범위 (ALL · FOLLOWING). FOLLOWING 은 나와 내가 팔로우한 사람. 기본 ALL") RankingScope scope,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "기간별 운동 볼륨 내 순위 조회",
            description = """
                    같은 기간·같은 기준으로 본인 순위만 돌려준다. 목록과 함께 그리라고 나눠 둔 것이라 페이지를 넘겨도 다시 부르지 않아도 된다.
                    기간 안에 중량 기록이 없으면 순위가 없으므로 rank 는 null, volume 은 0 이다.""")
    MyWorkoutVolumeRankResponse getMyWorkoutVolumeRank(
            UUID loginUserId,
            @Parameter(description = "집계 기간 (WEEKLY · MONTHLY)", required = true) RankingPeriod period,
            @Parameter(description = "순위를 매길 범위 (ALL · FOLLOWING). 기본 ALL") RankingScope scope
    );

    @Operation(
            summary = "기간별 운동 시간 랭킹 조회",
            description = """
                    기간 동안 실제 운동 시간(activeDuration 합, 초)으로 줄 세워 돌려준다. 기간은 KST 기준 이번 주(월요일 시작)·이번 달이다.
                    scope=FOLLOWING 이면 나와 내가 팔로우한 사람만 센다.
                    동점은 묶지 않고 순번을 준다. 정렬은 운동 시간 내림차순, 같으면 userId 오름차순으로 고정한다.""")
    PaginationResponse<WorkoutDurationRankingResponse> getWorkoutDurationRanking(
            UUID loginUserId,
            @Parameter(description = "집계 기간 (WEEKLY · MONTHLY)", required = true) RankingPeriod period,
            @Parameter(description = "순위를 매길 범위 (ALL · FOLLOWING). 기본 ALL") RankingScope scope,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "기간별 운동 시간 내 순위 조회",
            description = "같은 기간·범위로 본인 순위만 돌려준다. 기간 안에 운동 기록이 없으면 rank 는 null, duration 은 0 이다.")
    MyWorkoutDurationRankResponse getMyWorkoutDurationRank(
            UUID loginUserId,
            @Parameter(description = "집계 기간 (WEEKLY · MONTHLY)", required = true) RankingPeriod period,
            @Parameter(description = "순위를 매길 범위 (ALL · FOLLOWING). 기본 ALL") RankingScope scope
    );
}
