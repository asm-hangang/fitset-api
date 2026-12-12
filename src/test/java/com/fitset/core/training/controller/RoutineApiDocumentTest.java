package com.fitset.core.training.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("루틴 API 문서")
class RoutineApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "루틴";
    private static final UUID CLIENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");
    private static final UUID ROUTINE_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000101");
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");

    private static final String ROUTINE_BODY =
            """
            {
              "name": "가슴·삼두 루틴 A",
              "isAiGenerated": false,
              "exercises": [
                {
                  "exerciseId": "%s",
                  "sets": [
                    { "defaultWeight": 60.0, "targetReps": 10, "targetDuration": 0 }
                  ]
                }
              ]
            }"""
                    .formatted(BENCH_PRESS_ID);

    private static final FieldDescriptor[] ROUTINE_REQUEST_FIELDS = {
        fieldWithPath("name").type(STRING).description("루틴 이름. 필수, 50자 이하"),
        fieldWithPath("isAiGenerated")
                .type(BOOLEAN)
                .description("AI 가 만든 루틴 여부. 생략하면 false")
                .optional(),
        fieldWithPath("exercises").type(ARRAY).description("담을 종목(순서대로)"),
        fieldWithPath("exercises[].exerciseId").type(STRING).description("종목 ID"),
        fieldWithPath("exercises[].sets").type(ARRAY).description("세트(순서대로)"),
        fieldWithPath("exercises[].sets[].defaultWeight")
                .type(NUMBER)
                .description("목표 무게(kg). 0~1000. 생략하면 0")
                .optional(),
        fieldWithPath("exercises[].sets[].targetReps")
                .type(NUMBER)
                .description("목표 횟수. 0~1000. 생략하면 0")
                .optional(),
        fieldWithPath("exercises[].sets[].targetDuration")
                .type(NUMBER)
                .description("목표 시간(초). 0~86400. 생략하면 0")
                .optional()
    };

    private static final String ROUTINE_CREATE_BODY =
            ROUTINE_BODY.replaceFirst("\\{", "{\n  \"clientId\": \"" + CLIENT_ID + "\",");

    private static final FieldDescriptor[] ROUTINE_CREATE_REQUEST_FIELDS = Stream.concat(
                    Stream.of(fieldWithPath("clientId")
                            .type(STRING)
                            .description(
                                    "앱이 만든 식별자(UUID). 필수. 같은 사용자가 같은 clientId 로 다시 보내면 새로 만들지 않고 처음 만든 것을 그대로 돌려준다")),
                    Stream.of(ROUTINE_REQUEST_FIELDS))
            .toArray(FieldDescriptor[]::new);

    @Test
    @DisplayName("루틴 목록 조회")
    void getRoutines() throws Exception {
        given(routineService.getRoutines(LOGIN_USER_ID, null, PageQuery.of(0, 20)))
                .willReturn(new RoutineListResponse(
                        List.of(new RoutineListResponse.RoutineResponse(
                                ROUTINE_ID,
                                "가슴·삼두 루틴 A",
                                false,
                                1,
                                3,
                                Instant.parse("2026-09-27T09:00:00Z"),
                                Instant.parse("2026-09-20T09:00:00Z"),
                                null,
                                List.of(new RoutineListResponse.ExerciseResponse(BENCH_PRESS_ID, "벤치 프레스")))),
                        false));

        mockMvc.perform(get("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "routine-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("루틴 목록 조회")
                                .description(
                                        "본인 소유 루틴을 최근 수정 순으로 조회한다. 항목마다 종목 수·세트 수, 담은 종목(순서대로 ID·이름)과 마지막으로 이 루틴으로 운동한 시각(없으면 null)을 준다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다. "
                                                + "updatedSince 를 주면 그 시각 이후(초과)에 만들어졌거나 고쳐졌거나 지워진 루틴만 updatedAt 오름차순으로 준다. 지운 루틴은 deletedAt 이 채워져 온다(주지 않으면 지운 루틴은 빠지고 deletedAt 은 항상 null).")
                                .queryParameters(
                                        parameterWithName("updatedSince")
                                                .description("이 시각 이후(초과) 바뀐 루틴만 (ISO-8601). 생략하면 지우지 않은 전체")
                                                .optional(),
                                        parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수 (1~100). 기본 20")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("루틴 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("루틴 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("루틴 이름"),
                                        fieldWithPath("items[].isAiGenerated")
                                                .type(BOOLEAN)
                                                .description("AI 가 만든 루틴 여부"),
                                        fieldWithPath("items[].exerciseCount")
                                                .type(NUMBER)
                                                .description("종목 수"),
                                        fieldWithPath("items[].setCount")
                                                .type(NUMBER)
                                                .description("세트 수"),
                                        fieldWithPath("items[].lastPerformedAt")
                                                .type(STRING)
                                                .description("본인이 이 루틴으로 마지막 운동한 시각. 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].updatedAt")
                                                .type(STRING)
                                                .description("마지막 수정 시각"),
                                        fieldWithPath("items[].deletedAt")
                                                .type(STRING)
                                                .description("지운 시각. updatedSince 를 줬을 때 지운 루틴만 채워진다")
                                                .optional(),
                                        fieldWithPath("items[].exercises")
                                                .type(ARRAY)
                                                .description("담은 종목(순서대로)"),
                                        fieldWithPath("items[].exercises[].exerciseId")
                                                .type(STRING)
                                                .description("종목 ID"),
                                        fieldWithPath("items[].exercises[].exerciseName")
                                                .type(STRING)
                                                .description("종목 이름"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                                .build()));
    }

    @Test
    @DisplayName("루틴 상세 조회")
    void getRoutine() throws Exception {
        given(routineService.getRoutine(LOGIN_USER_ID, ROUTINE_ID))
                .willReturn(new RoutineDetailResponse(
                        ROUTINE_ID,
                        "가슴·삼두 루틴 A",
                        false,
                        List.of(new RoutineDetailResponse.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000301"),
                                BENCH_PRESS_ID,
                                "벤치 프레스",
                                ExerciseType.WEIGHT_AND_REPS,
                                0,
                                List.of(new RoutineDetailResponse.SetResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000401"),
                                        0,
                                        new BigDecimal("60.0"),
                                        10,
                                        0))))));

        mockMvc.perform(get("/api/v1/routines/{routineId}", ROUTINE_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "routine-detail",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("루틴 상세 조회")
                                .description("루틴 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
                                .pathParameters(parameterWithName("routineId").description("루틴 ID"))
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("루틴 ID"),
                                        fieldWithPath("name").type(STRING).description("루틴 이름"),
                                        fieldWithPath("isAiGenerated")
                                                .type(BOOLEAN)
                                                .description("AI 가 만든 루틴 여부"),
                                        fieldWithPath("exercises").type(ARRAY).description("담은 종목(순서대로)"),
                                        fieldWithPath("exercises[].id")
                                                .type(STRING)
                                                .description("루틴 안 종목 항목 ID"),
                                        fieldWithPath("exercises[].exerciseId")
                                                .type(STRING)
                                                .description("종목 ID"),
                                        fieldWithPath("exercises[].exerciseName")
                                                .type(STRING)
                                                .description("종목 이름"),
                                        fieldWithPath("exercises[].exerciseType")
                                                .type(STRING)
                                                .description("종목 기록 방식 (WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
                                        fieldWithPath("exercises[].sortOrder")
                                                .type(NUMBER)
                                                .description("종목 순서 (0 부터)"),
                                        fieldWithPath("exercises[].sets")
                                                .type(ARRAY)
                                                .description("세트(순서대로)"),
                                        fieldWithPath("exercises[].sets[].id")
                                                .type(STRING)
                                                .description("세트 ID"),
                                        fieldWithPath("exercises[].sets[].sortOrder")
                                                .type(NUMBER)
                                                .description("세트 순서 (0 부터)"),
                                        fieldWithPath("exercises[].sets[].defaultWeight")
                                                .type(NUMBER)
                                                .description("목표 무게(kg)"),
                                        fieldWithPath("exercises[].sets[].targetReps")
                                                .type(NUMBER)
                                                .description("목표 횟수"),
                                        fieldWithPath("exercises[].sets[].targetDuration")
                                                .type(NUMBER)
                                                .description("목표 시간(초)"))
                                .build()));
    }

    @Test
    @DisplayName("루틴 생성")
    void createRoutine() throws Exception {
        given(routineService.createRoutine(any(), any())).willReturn(new CreateRoutineResponse(ROUTINE_ID));

        mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ROUTINE_CREATE_BODY))
                .andExpect(status().isCreated())
                .andDo(document(
                        "routine-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("루틴 생성")
                                .description("이름·종목·세트 스냅샷으로 루틴을 만들고 만들어진 식별자를 돌려준다. "
                                        + "같은 clientId 로 다시 보내면 새로 만들지 않고 처음 만든 식별자를 201 로 돌려준다(본문 내용은 무시). "
                                        + "그 루틴을 이미 지웠으면 409 ROUTINE_DELETED.")
                                .requestFields(ROUTINE_CREATE_REQUEST_FIELDS)
                                .responseFields(
                                        fieldWithPath("routineId").type(STRING).description("만들어진 루틴 ID"))
                                .build()));
    }

    @Test
    @DisplayName("루틴 전체 수정")
    void updateRoutine() throws Exception {
        mockMvc.perform(put("/api/v1/routines/{routineId}", ROUTINE_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ROUTINE_BODY))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "routine-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("루틴 전체 수정")
                                .description("루틴 스냅샷을 통째로 교체한다(종목·세트 전량 삭제 후 재삽입). 본문 없이 204 로 답한다. 본인 소유만.")
                                .pathParameters(parameterWithName("routineId").description("루틴 ID"))
                                .requestFields(ROUTINE_REQUEST_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("루틴 삭제")
    void deleteRoutine() throws Exception {
        mockMvc.perform(delete("/api/v1/routines/{routineId}", ROUTINE_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "routine-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("루틴 삭제")
                                .description(
                                        "루틴을 지운다. 지운 루틴은 목록·상세에서 빠지고, 목록에 updatedSince 를 주면 deletedAt 과 함께 온다. 이 루틴으로 한 운동 기록은 루틴 없이 한 운동이 된다(routineId null). 본인 소유만.")
                                .pathParameters(parameterWithName("routineId").description("루틴 ID"))
                                .build()));
    }
}
