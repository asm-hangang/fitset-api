package com.fitset.stats.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.ApiDocumentTestSupport;
import com.fitset.stats.dto.WorkoutStatsResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class WorkoutStatsApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "통계";
    private static final LocalDate FROM = LocalDate.parse("2026-09-01");
    private static final LocalDate TO = LocalDate.parse("2026-09-30");

    @Test
    void 기간별_운동_기록_통계_조회() throws Exception {
        given(workoutStatsService.getWorkoutStats(LOGIN_USER_ID, FROM, TO)).willReturn(new WorkoutStatsResponse(
                new WorkoutStatsResponse.InnerPeriodResponse(FROM, TO),
                12, 11, 43200, 180, 1650,
                new BigDecimal("98450.00"), 2520,
                List.of(new WorkoutStatsResponse.InnerMuscleVolumeResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000501"), "가슴",
                                new BigDecimal("48.0"), new BigDecimal("32400.00")),
                        new WorkoutStatsResponse.InnerMuscleVolumeResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000502"), "삼두",
                                new BigDecimal("24.5"), new BigDecimal("16200.00")))));

        mockMvc.perform(get("/api/v1/workouts/stats")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("from", FROM.toString())
                        .param("to", TO.toString()))
                .andExpect(status().isOk())
                .andDo(document("stats-workout", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기간별 운동 기록 통계 조회")
                        .description("""
                                본인 운동 기록을 기간으로 접어 총량과 부위별 분포를 함께 돌려준다. 날짜 경계는 KST 기준이고 from·to 는 둘 다 포함한다.
                                workoutCount 는 기록 수, workoutDays 는 운동한 날짜 수(KST)다. 하루에 두 번 운동하면 workoutCount 2 · workoutDays 1 이다.
                                totalVolume 은 중량·횟수 종목(WEIGHT_AND_REPS)의 weight × reps 합이라 맨몸·시간 종목은 더해지지 않는다.
                                muscleDistribution 의 setCount 는 주 자극 1.0 · 보조 자극 0.5 로 센 가중 세트 수여서 소수이고, 합이 totalSetCount 와 같지 않다.
                                totalCalories 는 운동마다 그 시각의 체중으로 MET 3.5 × 체중(kg) × 운동 시간(시간)을 더한 값이고, 체중 기록이 하나도 없으면 null 이다.""")
                        .queryParameters(
                                parameterWithName("from").description("시작 날짜 (yyyy-MM-dd, KST 기준. 포함). 필수"),
                                parameterWithName("to").description("종료 날짜 (yyyy-MM-dd, KST 기준. 포함). 필수"))
                        .responseFields(
                                fieldWithPath("period").type(OBJECT).description("집계 기간"),
                                fieldWithPath("period.from").type(STRING).description("시작 날짜 (yyyy-MM-dd)"),
                                fieldWithPath("period.to").type(STRING).description("종료 날짜 (yyyy-MM-dd)"),
                                fieldWithPath("workoutCount").type(NUMBER).description("운동 기록 수"),
                                fieldWithPath("workoutDays").type(NUMBER).description("운동한 날짜 수 (KST)"),
                                fieldWithPath("totalActiveDuration").type(NUMBER).description("실제 운동 시간 합(초)"),
                                fieldWithPath("totalSetCount").type(NUMBER).description("세트 수 합"),
                                fieldWithPath("totalReps").type(NUMBER).description("횟수 합"),
                                fieldWithPath("totalVolume").type(NUMBER).description("총 볼륨(kg). WEIGHT_AND_REPS 종목의 weight × reps 합, 소수 둘째 자리"),
                                fieldWithPath("totalCalories").type(NUMBER).description("추정 소모 칼로리(kcal). 체중 기록이 없으면 null").optional(),
                                fieldWithPath("muscleDistribution").type(ARRAY).description("부위별 분포 (자극받은 부위만, 가중 세트 수 내림차순)"),
                                fieldWithPath("muscleDistribution[].muscleId").type(STRING).description("근육 ID"),
                                fieldWithPath("muscleDistribution[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("muscleDistribution[].setCount").type(NUMBER).description("가중 세트 수 (주 자극 1.0 · 보조 자극 0.5, 소수 첫째 자리)"),
                                fieldWithPath("muscleDistribution[].volume").type(NUMBER).description("가중 볼륨(kg) (주 자극 1.0 · 보조 자극 0.5, 소수 둘째 자리)"))
                        .build()));
    }
}
