package com.fitset.workout;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.common.dto.PageApiResponse;
import com.fitset.common.page.CursorSlice;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCalendarDayResponse;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "워크아웃", description = "운동 세션 기록 CRUD API")
@RestController
@RequestMapping("/workouts")
@RequiredArgsConstructor
public class WorkoutController {

    private final WorkoutService workoutService;

    @Operation(
            summary = "세션 이력 목록 조회",
            description = "본인 소유 워크아웃을 최신순으로 조회한다. 응답의 page.lastCursor 를 cursor 로 넘겨 다음 페이지를 잇는다.")
    @GetMapping(version = "1")
    public ResponseEntity<PageApiResponse<WorkoutSummaryResponse>> getWorkouts(
            @LoginUser UUID loginUserId,
            @Parameter(description = "조회할 달 (yyyy-MM, KST 기준). 생략하면 전체 기간.")
            @RequestParam(required = false) String yearMonth,
            @Parameter(description = "직전 응답의 page.lastCursor. 첫 페이지는 생략한다.")
            @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지당 개수 (1~100)") @RequestParam(defaultValue = "20") int limit
    ) {
        CursorSlice<Workout> page = workoutService.getWorkouts(loginUserId, yearMonth, cursor, limit);

        return ResponseEntity.ok(PageApiResponse.of(page.map(WorkoutSummaryResponse::of)));
    }

    @Operation(
            summary = "월별 운동 달력 조회",
            description = "한 달 동안 운동한 날을 날짜별 집계로 조회한다. 날짜 경계는 KST 기준이다.")
    @GetMapping(path = "/calendar", version = "1")
    public ResponseEntity<ListApiResponse<WorkoutCalendarDayResponse>> getWorkoutCalendar(
            @LoginUser UUID loginUserId,
            @Parameter(description = "조회할 달 (yyyy-MM, KST 기준)", required = true)
            @RequestParam(required = false) String yearMonth
    ) {
        return ResponseEntity.ok(ListApiResponse.of(workoutService.getWorkoutCalendar(loginUserId, yearMonth)
                .stream().map(WorkoutCalendarDayResponse::of).toList()));
    }

    @Operation(summary = "세션 상세 조회", description = "워크아웃 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
    @GetMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<WorkoutDetailResponse> getWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId
    ) {
        return ResponseEntity.ok(WorkoutDetailResponse.of(workoutService.getWorkout(loginUserId, workoutId)));
    }

    @Operation(summary = "완성 세션 커밋", description = "완료된 세션 전체(종목·세트)를 스냅샷으로 커밋한다.")
    @PostMapping(version = "1")
    public ResponseEntity<WorkoutDetailResponse> createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody WorkoutCommitRequest request
    ) {
        Map<UUID, Exercise> exercises = workoutService.readExercises(request.exerciseIds());
        WorkoutDetailResponse data =
                WorkoutDetailResponse.of(workoutService.createWorkout(request.toWorkout(loginUserId, exercises)));

        return ResponseEntity.created(URI.create("/api/v1/workouts/" + data.id())).body(data);
    }

    @Operation(summary = "세션 전체 수정", description = "세션 스냅샷을 통째로 교체한다(하위 트리 전량 삭제 후 재삽입). 본인 소유만.")
    @PutMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<WorkoutDetailResponse> replaceWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId,
            @Valid @RequestBody WorkoutCommitRequest request
    ) {
        Map<UUID, Exercise> exercises = workoutService.readExercises(request.exerciseIds());

        return ResponseEntity.ok(WorkoutDetailResponse.of(
                workoutService.replaceWorkout(loginUserId, workoutId, request.toWorkout(loginUserId, exercises))));
    }

    @Operation(summary = "세션 삭제", description = "워크아웃과 하위 종목·세트를 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<Void> deleteWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId
    ) {
        workoutService.deleteWorkout(loginUserId, workoutId);

        return ResponseEntity.noContent().build();
    }
}
