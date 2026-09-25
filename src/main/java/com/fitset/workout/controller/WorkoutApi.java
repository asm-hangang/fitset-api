package com.fitset.workout.controller;

import com.fitset._common.dto.ListApiResponse;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.workout.dto.WorkoutCalendarDayResponse;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.ExerciseRecordResponse;
import com.fitset.workout.dto.ExerciseSetHistoryResponse;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;

@Tag(name = "워크아웃", description = "운동 기록 CRUD API")
public interface WorkoutApi {

    @Operation(
            summary = "운동 기록 목록 조회",
            description = "본인 운동 기록을 최신순으로 조회한다. 항목마다 루틴 이름(루틴 없이 했거나 루틴이 지워졌으면 null)·종목 수·총 볼륨을 준다. routineId 를 주면 그 루틴으로 한 기록만 준다(루틴 상세의 회차별 볼륨 추이). page 를 올려 가며 다음 페이지를 잇고, page.hasNext 가 false 면 끝이다. "
                    + "updatedSince 를 주면 그 시각 이후(초과)에 만들어졌거나 고쳐졌거나 지워진 기록만 updatedAt 오름차순으로 준다. 지운 기록은 deletedAt 이 채워져 온다(주지 않으면 지운 기록은 빠지고 deletedAt 은 항상 null).")
    PaginationResponse<WorkoutSummaryResponse> getWorkouts(
            UUID loginUserId,
            @Parameter(description = "조회할 달 (yyyy-MM, KST 기준). 생략하면 전체 기간.") YearMonth yearMonth,
            @Parameter(description = "이 루틴으로 한 기록만. 생략하면 전체.") UUID routineId,
            @Parameter(description = "이 시각 이후(초과) 바뀐 기록만 (ISO-8601). 생략하면 지우지 않은 전체.") Instant updatedSince,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "월별 운동 달력 조회",
            description = "한 달 동안 운동한 날을 날짜별 집계(횟수·운동 시간·총 볼륨)로 조회한다. 날짜 경계는 KST 기준이다.")
    ListApiResponse<WorkoutCalendarDayResponse> getWorkoutCalendar(
            UUID loginUserId,
            @Parameter(description = "조회할 달 (yyyy-MM, KST 기준)", required = true) YearMonth yearMonth
    );

    @Operation(
            summary = "종목별 기록 요약",
            description = "내가 한 종목마다 최고 중량·최고 1RM·누적 볼륨·누적 세트·마지막으로 한 시각을 조회한다. 마지막으로 한 순. 본인 기록만.")
    ListApiResponse<ExerciseRecordResponse> getExerciseRecords(UUID loginUserId);

    @Operation(
            summary = "종목별 세트 기록 조회",
            description = "한 종목으로 기록한 세트를 남긴 시각 역순으로 조회한다. 세트마다 운동한 시각(performedAt)과 1RM 추정치를 준다. 그 종목의 최고 기록인 세트는 personalRecord 가 true 다. 본인 기록만.")
    PaginationResponse<ExerciseSetHistoryResponse> getExerciseSetHistories(
            UUID loginUserId,
            @Parameter(description = "종목 ID", required = true) UUID exerciseId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "운동 기록 상세 조회", description = "운동 기록 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
    WorkoutDetailResponse getWorkout(
            UUID loginUserId,
            @Parameter(description = "운동 기록 ID", required = true) UUID workoutId
    );

    @Operation(
            summary = "운동 기록 저장",
            description = "완료한 운동을 종목·세트까지 통째로 기록하고, 저장된 상세를 조회와 같은 모양으로 돌려준다. "
                    + "이번 운동이 최고 기록을 갈아치웠다면 그 세트의 personalRecord 가 true 다. "
                    + "설정의 운동 기록 자동 공유가 켜져 있으면 전체 공개·무게 공개·한마디 없이 피드도 함께 만든다.")
    WorkoutDetailResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request);

    @Operation(summary = "운동 기록 전체 수정", description = "운동 기록을 통째로 교체한다(종목·세트 전량 삭제 후 재삽입). 본문 없이 204 로 답한다. 본인 소유만.")
    void updateWorkout(
            UUID loginUserId,
            @Parameter(description = "운동 기록 ID", required = true) UUID workoutId,
            CreateWorkoutRequest request
    );

    @Operation(summary = "운동 기록 삭제", description = "운동 기록을 지운다. 지운 기록은 목록·상세·통계에서 빠지고, 목록에 updatedSince 를 주면 deletedAt 과 함께 온다. 본인 소유만.")
    void deleteWorkout(
            UUID loginUserId,
            @Parameter(description = "운동 기록 ID", required = true) UUID workoutId
    );
}
