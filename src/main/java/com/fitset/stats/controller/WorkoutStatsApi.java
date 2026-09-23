package com.fitset.stats.controller;

import com.fitset.stats.dto.WorkoutStatsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;

@Tag(name = "통계", description = "운동 기록 통계 조회 API")
public interface WorkoutStatsApi {

    @Operation(
            summary = "기간별 운동 기록 통계 조회",
            description = """
                    본인 운동 기록을 기간으로 접어 총량과 부위별 분포를 함께 돌려준다. 날짜 경계는 KST 기준이고 from·to 는 둘 다 포함한다.
                    workoutCount 는 기록 수, workoutDays 는 운동한 날짜 수(KST)다. 하루에 두 번 운동하면 workoutCount 2 · workoutDays 1 이다.
                    totalVolume 은 중량·횟수 종목(WEIGHT_AND_REPS)의 weight × reps 합이라 맨몸·시간 종목은 더해지지 않는다.
                    muscleDistribution 의 setCount 는 주 자극 1.0 · 보조 자극 0.5 로 센 가중 세트 수여서 소수이고, 합이 totalSetCount 와 같지 않다.""")
    WorkoutStatsResponse getWorkoutStats(
            UUID loginUserId,
            @Parameter(description = "시작 날짜 (yyyy-MM-dd, KST 기준. 포함)", required = true) LocalDate from,
            @Parameter(description = "종료 날짜 (yyyy-MM-dd, KST 기준. 포함)", required = true) LocalDate to
    );
}
